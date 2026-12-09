package com.lhy.wcwt.compat.plus;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.inventories.InternalInventory;
import appeng.api.networking.IGrid;
import appeng.helpers.patternprovider.PatternContainer;
import appeng.util.inv.filter.IAEItemFilter;
import com.extendedae_plus.network.ReturnLastPatternC2SPacket;
import com.lhy.wcwt.compat.JecSearchCompat;
import com.lhy.wcwt.compat.PatternDiskUploadCompat;
import com.lhy.wcwt.util.PatternUploadMetadata;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class PlusEncodingUpload {
    private PlusEncodingUpload() {
    }

    public static UniqueUploadResult uploadUniqueMatch(ServerPlayer player, @Nullable IGrid grid,
                                                       ItemStack encodedPattern, @Nullable String searchText,
                                                       List<Component> localizedProviderMatches,
                                                       List<PatternContainer> diskCandidates) {
        return uploadToNameGroup(player, grid, encodedPattern, PlusMapping.resolveProviderSearchKey(searchText), true,
                localizedProviderMatches, diskCandidates);
    }

    public static UniqueUploadResult uploadToNameGroup(ServerPlayer player, @Nullable IGrid grid,
                                                       ItemStack encodedPattern, String query, boolean rememberUpload) {
        return uploadToNameGroup(player, grid, encodedPattern, query, rememberUpload, List.of(), List.of());
    }

    private static UniqueUploadResult uploadToNameGroup(ServerPlayer player, @Nullable IGrid grid,
                                                        ItemStack encodedPattern, String query, boolean rememberUpload,
                                                        List<Component> localizedProviderMatches,
                                                        List<PatternContainer> diskCandidates) {
        if (player == null || grid == null || encodedPattern == null || encodedPattern.isEmpty()
                || !PatternDetailsHelper.isEncodedPattern(encodedPattern)) {
            return UniqueUploadResult.of(Status.NO_MATCH);
        }
        if (query.isEmpty()) {
            return UniqueUploadResult.of(Status.NO_SEARCH_KEY);
        }
        List<PatternContainer> providers = PlusPatternUploadApi.listAvailableProvidersFromGrid(grid);
        List<PatternContainer> matches = new ArrayList<>();
        var candidates = new ArrayList<>(providers);
        for (var candidate : diskCandidates) {
            if (!candidates.contains(candidate)
                    && PatternDiskUploadCompat.supports(candidate.getTerminalPatternInventory())) {
                candidates.add(candidate);
            }
        }
        String targetName = null;
        Component localizedName = null;
        for (PatternContainer provider : candidates) {
            String name = PlusMapping.getProviderDisplayName(provider);
            var group = localizedProviderMatches.isEmpty() ? null : provider.getTerminalGroup();
            // The client searches translated labels. Recheck each name against live, accessible providers.
            boolean localizedMatch = group != null && localizedProviderMatches.contains(group.name());
            if (localizedMatch) {
                if (localizedName != null && !localizedName.equals(group.name())) {
                    return UniqueUploadResult.of(Status.AMBIGUOUS);
                }
                localizedName = group.name();
            }
            if (!localizedMatch && !JecSearchCompat.contains(name, query)) {
                continue;
            }
            if (targetName == null) {
                targetName = name;
            } else if (!targetName.equals(name)) {
                return UniqueUploadResult.of(Status.AMBIGUOUS);
            }
            matches.add(provider);
        }
        if (targetName == null || (localizedName == null && !localizedProviderMatches.isEmpty())) {
            return UniqueUploadResult.of(Status.NO_MATCH);
        }
        ItemStack remaining = encodedPattern.copy();
        EncodedPatternFilter filter = new EncodedPatternFilter();
        for (PatternContainer provider : matches) {
            InternalInventory inv = provider.getTerminalPatternInventory();
            if (inv == null) {
                continue;
            }
            if (PatternDiskUploadCompat.supports(inv)) {
                int previous = findUniquePatternSlot(inv, remaining);
                ItemStack leftover = PatternDiskUploadCompat.insert(inv, remaining);
                if (leftover.isEmpty()) {
                    int slot = previous == -1
                            ? findUniquePatternSlot(provider.getTerminalPatternInventory(), remaining) : -1;
                    return new UniqueUploadResult(Status.UPLOADED, targetName, slot, provider);
                }
                continue;
            }
            ItemStack[] before = snapshot(inv);
            remaining = PlusPatternUploadApi.insertIntoAccessiblePatternSlots(provider, remaining, filter);
            int slot = firstChangedSlot(inv, before);
            if (rememberUpload && slot >= 0) {
                PlusPatternUploadApi.recordProviderUpload(
                        player, encodeProviderIndex(providers, provider), provider, slot);
            }
            if (remaining.isEmpty()) {
                return new UniqueUploadResult(Status.UPLOADED, targetName, slot);
            }
        }
        return new UniqueUploadResult(Status.NO_SPACE, targetName, -1);
    }

    public static void recordLastProviderUpload(ServerPlayer player, @Nullable IGrid grid,
                                                PatternContainer provider, int slot) {
        if (player == null || grid == null || provider == null || slot < 0) {
            return;
        }
        List<PatternContainer> providers = PlusPatternUploadApi.listAvailableProvidersFromGrid(grid);
        PlusPatternUploadApi.recordProviderUpload(
                player, encodeProviderIndex(providers, provider), provider, slot);
    }

    public static void handleReturnLastPattern(net.neoforged.neoforge.network.handling.IPayloadContext context) {
        if (PlusPresence.available()) {
            ReturnLastPatternC2SPacket.handle(ReturnLastPatternC2SPacket.INSTANCE, context);
        }
    }

    private static long encodeProviderIndex(List<PatternContainer> providers, PatternContainer provider) {
        int index = providers.indexOf(provider);
        return index >= 0 ? -1L - index : Long.MIN_VALUE;
    }

    private static int findUniquePatternSlot(@Nullable InternalInventory inventory, ItemStack pattern) {
        int result = -1;
        if (inventory != null) {
            for (int slot = 0; slot < inventory.size(); slot++) {
                if (PatternUploadMetadata.isSamePatternIgnoringUploadData(inventory.getStackInSlot(slot), pattern)) {
                    if (result >= 0) {
                        return -2;
                    }
                    result = slot;
                }
            }
        }
        return result;
    }

    private static ItemStack[] snapshot(InternalInventory inv) {
        ItemStack[] before = new ItemStack[inv.size()];
        for (int i = 0; i < inv.size(); i++) {
            before[i] = inv.getStackInSlot(i).copy();
        }
        return before;
    }

    private static int firstChangedSlot(InternalInventory inv, ItemStack[] before) {
        for (int i = 0; i < before.length && i < inv.size(); i++) {
            if (!ItemStack.matches(before[i], inv.getStackInSlot(i))) {
                return i;
            }
        }
        return -1;
    }

    public enum Status {
        UPLOADED, NO_SEARCH_KEY, NO_MATCH, AMBIGUOUS, NO_SPACE
    }

    public record UniqueUploadResult(Status status, String providerName, int slot,
                                     @Nullable PatternContainer diskProvider) {
        private UniqueUploadResult(Status status, String providerName, int slot) {
            this(status, providerName, slot, null);
        }
        private static UniqueUploadResult of(Status status) {
            return new UniqueUploadResult(status, "", -1);
        }

        public boolean uploaded() {
            return status == Status.UPLOADED;
        }
    }

    private static final class EncodedPatternFilter implements IAEItemFilter {
        @Override
        public boolean allowExtract(InternalInventory inv, int slot, int amount) {
            return true;
        }

        @Override
        public boolean allowInsert(InternalInventory inv, int slot, ItemStack stack) {
            return !stack.isEmpty() && PatternDetailsHelper.isEncodedPattern(stack);
        }
    }
}
