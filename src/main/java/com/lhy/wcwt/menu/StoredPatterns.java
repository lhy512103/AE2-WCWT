package com.lhy.wcwt.menu;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.AEKey;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.api.IExtendedUIHost;
import com.lhy.wcwt.compat.AdvancedAePatternCompat;
import com.lhy.wcwt.compat.CrystalScienceCompat;
import com.lhy.wcwt.compat.LightningTechOverloadCompat;
import com.lhy.wcwt.helpers.WirelessComprehensiveWorkTerminalMenuHost;
import com.lhy.wcwt.pattern.EncodedPatternEdits;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.UnaryOperator;

/**
 * Server: changes to the encoded patterns in the terminal. They apply to the pattern cache, or to the pattern in the
 * encoding area while the cache is hidden.
 */
final class StoredPatterns {
    private static final boolean DEBUG = Boolean.getBoolean("wcwt.debug.advanced");

    private final WirelessComprehensiveWorkTerminalMenu menu;
    private final WirelessComprehensiveWorkTerminalMenuHost host;
    private final PatternEncodingArea encoding;

    StoredPatterns(WirelessComprehensiveWorkTerminalMenu menu, WirelessComprehensiveWorkTerminalMenuHost host,
                   PatternEncodingArea encoding) {
        this.menu = menu;
        this.host = host;
        this.encoding = encoding;
    }

    private List<Slot> slots() {
        return menu.isTerminalCollapsed() ? List.of(encoding.encodedSlot())
                : menu.getSlots(WcwtSlotSemantics.WCWT_PATTERN_CACHE);
    }

    private Level level() {
        return menu.getPlayer().level();
    }

    /** Edits all patterns. The edit returns the same stack if it does not apply. */
    void edit(UnaryOperator<ItemStack> edit) {
        for (var slot : slots()) {
            var pattern = slot.getItem();
            var edited = edit.apply(pattern);
            if (edited != pattern) {
                slot.set(edited);
            }
        }
        menu.broadcastChanges();
    }

    void select(int index) {
        var slots = menu.getSlots(WcwtSlotSemantics.WCWT_PATTERN_CACHE);
        if (index >= 0 && index < slots.size()
                && PatternDetailsHelper.decodePattern(slots.get(index).getItem(), level()) != null) {
            host.setSelectedPatternIndex(index);
        } else {
            host.clearSelection();
        }
        menu.broadcastChanges();
    }

    @Nullable
    private Slot selected() {
        var slots = slots();
        int index = menu.isTerminalCollapsed() ? 0 : host.getSelectedPatternIndex();
        return index >= 0 && index < slots.size() ? slots.get(index) : null;
    }

    /** There is nothing left in the selected slot. */
    private void forgetSelection() {
        if (!menu.isTerminalCollapsed()) {
            host.clearSelection();
        }
        menu.broadcastChanges();
    }

    /** Copies the selected pattern once, for one blank pattern. */
    void copySelected() {
        var source = selected();
        var target = menu.getSlots(WcwtSlotSemantics.COPY_PATTERN).getFirst();
        if (source == null) {
            return;
        }
        if (PatternDetailsHelper.decodePattern(source.getItem(), level()) == null) {
            forgetSelection();
            return;
        }
        var present = target.getItem();
        var copy = source.getItem().copyWithCount(present.getCount() + 1);
        if (!present.isEmpty() && (!ItemStack.isSameItemSameComponents(present, copy)
                || copy.getCount() > copy.getMaxStackSize())) {
            return;
        }
        if (!encoding.useBlankPattern()) {
            encoding.refillBlankPatterns();
            if (!encoding.useBlankPattern()) {
                debug("There is no blank pattern for a copy");
                return;
            }
        }
        target.set(copy);
        menu.broadcastChanges();
    }

    /** Sets from which side the selected pattern pushes an ingredient; this makes it an Advanced AE pattern. */
    void setDirection(AEKey ingredient, @Nullable Direction direction) {
        var slot = selected();
        if (slot == null || !AdvancedAePatternCompat.available()) {
            debug("There is no pattern for the direction {}", direction);
            return;
        }
        var pattern = slot.getItem();
        if (pattern.isEmpty()) {
            forgetSelection();
            return;
        }
        var edited = EncodedPatternEdits.setDirection(pattern, level(), ingredient, direction);
        debug("{} from {} changes {} to {}", ingredient, direction, pattern, edited);
        if (edited != pattern) {
            slot.set(edited);
            menu.broadcastChanges();
        }
    }

    /** Turns one pattern of each stack into a resonating pattern of AE2 Crystal Science. */
    void convertToResonating() {
        // The slots for the results are disabled while their panel is closed, and a disabled slot drops writes.
        if (host.getCurrentExtendedUI() != IExtendedUIHost.ExtendedUIType.RESONATING_LIGHTNING_PATTERN_CODING) {
            return;
        }
        int converted = 0;
        boolean full = false;
        for (var slot : slots()) {
            var resonating = slot.hasItem() ? CrystalScienceCompat.encodeResonating(slot.getItem()) : ItemStack.EMPTY;
            if (resonating.isEmpty()) {
                continue;
            }
            if (!storeResonating(resonating.copyWithCount(1))) {
                full = true;
                break;
            }
            slot.remove(1);
            converted++;
        }
        if (converted > 0) {
            tell("message.wcwt.rlpc.resonating_converted", converted);
        } else if (!full) {
            tell("message.wcwt.rlpc.resonating_only_processing");
        }
        if (full) {
            tell("message.wcwt.rlpc.resonating_storage_full");
        }
        var selected = selected();
        if (selected != null && !selected.hasItem()) {
            forgetSelection();
        } else {
            menu.broadcastChanges();
        }
    }

    private boolean storeResonating(ItemStack pattern) {
        for (var slot : menu.getSlots(WcwtSlotSemantics.WCWT_RESONATING_STORAGE)) {
            if (!slot.hasItem()) {
                slot.set(pattern);
                return ItemStack.matches(slot.getItem(), pattern);
            }
        }
        return false;
    }

    /** Turns the selected pattern into an overload pattern of AE2 Lightning Tech. */
    void convertToOverload(int[] inputIdOnlySlots, int[] outputIdOnlySlots) {
        var slot = selected();
        if (slot == null) {
            tell("message.wcwt.rlpc.no_selected_pattern");
            return;
        }
        var source = slot.getItem();
        if (source.isEmpty()) {
            forgetSelection();
            return;
        }
        boolean wasOverload = LightningTechOverloadCompat.isOverloadPattern(source);
        var overload = LightningTechOverloadCompat.convertToOverload(source, level(),
                menu.getPlayer().registryAccess(), inputIdOnlySlots, outputIdOnlySlots);
        if (overload.isEmpty()) {
            tell("message.wcwt.rlpc.overload_unsupported");
            return;
        }
        slot.set(overload.copyWithCount(source.getCount()));
        if (!wasOverload) {
            tell("message.wcwt.rlpc.overload_converted");
        }
        menu.broadcastChanges();
    }

    private void tell(String translationKey, Object... args) {
        if (menu.getPlayer() instanceof ServerPlayer player) {
            player.sendSystemMessage(Component.translatable(translationKey, args));
        }
    }

    private static void debug(String message, Object... args) {
        if (DEBUG) {
            WcwtMod.LOGGER.info("WCWT advanced coding: " + message, args);
        }
    }
}
