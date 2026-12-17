package com.lhy.wcwt.menu;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.core.definitions.AEItems;
import appeng.parts.encoding.EncodingMode;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.compat.CompatErrors;
import com.lhy.wcwt.compat.ExtendedAePlusPatternMetadata;
import com.lhy.wcwt.compat.UselessModCompat;
import com.lhy.wcwt.compat.plus.PlusPresence;
import com.lhy.wcwt.network.PatternProviderFocusPacket;
import com.lhy.wcwt.practice.WcwtPractice;
import com.lhy.wcwt.util.PatternUploadMetadata;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Server: turns the contents of the encoding area into a pattern. The pattern goes to a machine, to the pattern cache
 * or to the slot for editing.
 */
final class PatternEncoder {
    private static final boolean DEBUG = Boolean.getBoolean("wcwt.debug.encode");
    private static final String CRAFTING_SEARCH_TEXT = "crafting";

    private final WirelessComprehensiveWorkTerminalMenu menu;
    private final ServerPlayer player;
    private final PatternEncodingArea area;
    private final PatternProviderSync providers;
    private final WcwtPatternUploadTargets uploadTargets;

    /**
     * @param searchText     names the machine to upload to; without it, the recipe does
     * @param keepInEditSlot whether a pattern that was not uploaded stays in the slot for editing
     * @param machineNames   what the player's language calls the machines for the search text
     */
    record Request(EncodingMode mode, boolean upload, @Nullable String searchText, boolean keepInEditSlot,
                   List<Component> machineNames) {
    }

    PatternEncoder(WirelessComprehensiveWorkTerminalMenu menu, ServerPlayer player, PatternEncodingArea area,
                   PatternProviderSync providers, WcwtPatternUploadTargets uploadTargets) {
        this.menu = menu;
        this.player = player;
        this.area = area;
        this.providers = providers;
        this.uploadTargets = uploadTargets;
    }

    void encode(Request request) {
        area.refillBlankPatterns();
        var mode = request.mode();
        PatternEncodingArea.Encoded encoded;
        try {
            encoded = area.encode(mode);
        } catch (Exception | LinkageError e) {
            CompatErrors.report("encode a " + mode.name().toLowerCase(java.util.Locale.ROOT) + " pattern", e);
            return;
        }
        boolean omniversal = mode == EncodingMode.PROCESSING && area.hasOmniversalRecipe();
        if (encoded == null) {
            debug("The contents are no {} recipe", mode);
            if (!area.hasOmniversalRecipe()) {
                area.eraseEncodedPattern();
            }
            return;
        }
        var slot = area.encodedSlot();
        boolean editing = PatternDetailsHelper.isEncodedPattern(slot.getItem());
        if (!area.takeBlankPattern()) {
            debug("There is no blank pattern, or something else is in the slot: {}", slot.getItem());
            return;
        }

        var searchText = searchText(request, encoded.recipe());
        ExtendedAePlusPatternMetadata.writeEncoder(encoded.pattern(), player.getScoreboardName());
        PatternUploadMetadata.write(encoded.pattern(), searchText);
        area.forgetOmniversalRecipe();
        slot.set(encoded.pattern());
        area.refreshPreview(mode);
        debug("Encoded {} for '{}'", encoded.pattern(), searchText);

        // Other mods can already have converted or taken the pattern, so only the slot tells what there is.
        if (slot.hasItem()) {
            if (omniversal ? uploadOmniversal(slot.getItem())
                    : request.upload() && upload(mode, slot.getItem(), searchText, request.machineNames())) {
                slot.set(ItemStack.EMPTY);
            } else {
                store(slot, request, editing, omniversal);
            }
        }
        area.refillBlankPatterns();
        menu.broadcastChanges();
    }

    /** Moves the pattern to the cache if it belongs there. */
    private void store(Slot slot, Request request, boolean editing, boolean omniversal) {
        boolean cached = false;
        if (!editing && !menu.isTerminalCollapsed() && !(request.upload() && request.keepInEditSlot())) {
            for (var cacheSlot : menu.getSlots(WcwtSlotSemantics.WCWT_PATTERN_CACHE)) {
                if (!cacheSlot.hasItem()) {
                    cacheSlot.set(slot.getItem());
                    slot.set(ItemStack.EMPTY);
                    cached = true;
                    break;
                }
            }
        }
        if (request.upload() && request.mode() == EncodingMode.PROCESSING && !omniversal && PlusPresence.available()) {
            player.sendSystemMessage(Component.translatable(
                    cached ? "message.wcwt.upload.in_cache" : "message.wcwt.upload.in_editor"), true);
        }
    }

    @Nullable
    private static String searchText(Request request, @Nullable ResourceLocation recipe) {
        if (request.searchText() != null && !request.searchText().isBlank()) {
            return request.searchText().trim();
        }
        if (recipe != null) {
            return recipe.toString();
        }
        return request.mode() == EncodingMode.PROCESSING ? null : CRAFTING_SEARCH_TEXT;
    }

    private boolean uploadOmniversal(ItemStack pattern) {
        var result = UselessModCompat.upload(menu.getMenuHost(), pattern, player);
        if (result == UselessModCompat.UploadResult.DUPLICATE && !area.returnBlankPatterns(1)) {
            player.getInventory().placeItemBackInInventory(AEItems.BLANK_PATTERN.stack(), false);
        }
        return result != UselessModCompat.UploadResult.SKIPPED;
    }

    private boolean upload(EncodingMode mode, ItemStack pattern, @Nullable String searchText,
                           List<Component> machineNames) {
        try {
            if (player.level().dimension().equals(WcwtPractice.DIMENSION)) {
                return WcwtPractice.upload(player, pattern, mode, searchText, menu.practiceEncodingInputs(),
                        menu.practiceEncodingOutputs());
            }
            if (mode != EncodingMode.PROCESSING) {
                var result = uploadTargets.uploadToMatrix(pattern);
                debug("Crafting systems: {}", result);
                switch (result.state()) {
                    case UPLOADED, DUPLICATE_RETURNED -> {
                        showUploaded(searchText, result.providerId(), result.slot());
                        return true;
                    }
                    case AMBIGUOUS -> player.sendSystemMessage(
                            Component.translatable("message.wcwt.auto_upload_ambiguous"));
                    default -> {
                    }
                }
                if (!result.state().allowsProviderFallback()) {
                    return false;
                }
            }
            return uploadToProvider(pattern, searchText, machineNames);
        } catch (RuntimeException | LinkageError e) {
            // The pattern is already in its slot, so this is the same as if no machine had taken it.
            CompatErrors.report("upload an encoded pattern", e);
            return false;
        }
    }

    private boolean uploadToProvider(ItemStack pattern, @Nullable String searchText, List<Component> machineNames) {
        var result = uploadTargets.uploadToMatchingProvider(pattern, searchText, machineNames);
        debug("Providers for '{}': {}", searchText, result);
        if (result == null) {
            return false;
        }
        player.sendSystemMessage(switch (result.status()) {
            case UPLOADED -> Component.translatable("extendedae_plus.screen.upload.auto_upload_success",
                    result.providerName());
            case NO_SEARCH_KEY -> Component.translatable("message.wcwt.upload.no_search_key");
            case NO_MATCH -> Component.translatable("message.wcwt.upload.no_match", searchText == null ? "" : searchText);
            case AMBIGUOUS -> Component.translatable("message.wcwt.upload.multiple_names", searchText);
            case NO_SPACE -> Component.translatable("message.wcwt.upload.no_space", result.providerName());
        });
        if (!result.uploaded()) {
            return false;
        }
        showUploaded(searchText, result.providerId(), result.slot());
        return true;
    }

    private void showUploaded(@Nullable String searchText, long providerId, int slot) {
        providers.sendChanges(player, searchText);
        if (providerId > 0 && slot >= 0) {
            PacketDistributor.sendToPlayer(player, new PatternProviderFocusPacket(providerId, slot));
        }
    }

    private static void debug(String message, Object... args) {
        if (DEBUG) {
            WcwtMod.LOGGER.info("WCWT encoding: " + message, args);
        }
    }
}
