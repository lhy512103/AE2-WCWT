package com.lhy.wcwt.menu;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.inventories.InternalInventory;
import appeng.api.networking.IGrid;
import appeng.helpers.patternprovider.PatternContainer;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.compat.ExtendedAePlusMatrixUploadCompat;
import com.lhy.wcwt.compat.LightningTechCraftingUploadCompat;
import com.lhy.wcwt.compat.NeoEcoApiCompat;
import com.lhy.wcwt.compat.PatternDiskUploadCompat;
import com.lhy.wcwt.compat.plus.PlusEncodingUpload;
import com.lhy.wcwt.compat.plus.PlusPatternUploadApi;
import com.lhy.wcwt.compat.plus.PlusPresence;
import com.lhy.wcwt.config.WcwtServerConfig;
import com.lhy.wcwt.network.PatternProviderListPacket;
import com.lhy.wcwt.util.PatternProviderIds;
import com.lhy.wcwt.util.PatternProviderSorts;
import com.lhy.wcwt.util.PatternUploadMetadata;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.IntPredicate;
import java.util.function.Supplier;

/**
 * Pattern providers reachable from a terminal menu, and uploading a freshly encoded pattern to them:
 * Lightning Tech's Tianshu array, ECO storage, the ExtendedAE Plus assembler matrix, or a uniquely
 * matching provider.
 */
final class WcwtPatternUploadTargets {
    private static final boolean DEBUG_PATTERN_UPLOAD = Boolean.getBoolean("wcwt.debug.patternUpload");

    private final Supplier<@Nullable IGrid> grid;
    private final Supplier<Player> player;
    private final BooleanSupplier serverSide;
    private final IntPredicate returnBlankPatterns;

    /**
     * Vanilla {@code broadcastChanges} reads every provider slot each tick and each read resolves its
     * provider, so a network-wide scan is reused for the rest of the server tick. The scan itself is cheap;
     * sorting needs every provider's terminal group, so the sorted view is only built once something asks for
     * it, and slot lookups go through an id map instead.
     */
    private DiskUpload lastDiskUpload;

    private long cachedScanTick = Long.MIN_VALUE;
    @Nullable
    private List<PatternContainer> cachedScan;
    @Nullable
    private Map<Long, PatternContainer> cachedById;
    @Nullable
    private List<PatternContainer> cachedSorted;

    WcwtPatternUploadTargets(Supplier<@Nullable IGrid> grid, Supplier<Player> player, BooleanSupplier serverSide,
                             IntPredicate returnBlankPatterns) {
        this.grid = grid;
        this.player = player;
        this.serverSide = serverSide;
        this.returnBlankPatterns = returnBlankPatterns;
    }

    /** Visible providers in terminal order. */
    List<PatternContainer> providers() {
        if (!refreshScanForTick()) {
            return sortedCopy(scanProviders());
        }
        if (cachedSorted == null) {
            cachedSorted = sortedCopy(cachedScan);
        }
        return cachedSorted;
    }

    /** The provider a client slot mapping refers to, or {@code null} once it is gone. */
    @Nullable
    PatternContainer providerById(long id) {
        if (id <= 0) {
            return null;
        }
        if (!refreshScanForTick()) {
            return PatternProviderIds.find(scanProviders(), id);
        }
        if (cachedById == null) {
            var byId = new HashMap<Long, PatternContainer>(cachedScan.size() * 2);
            for (var provider : cachedScan) {
                byId.put(PatternProviderIds.idOf(provider), provider);
            }
            cachedById = byId;
        }
        return cachedById.get(id);
    }

    /** @return whether the per-tick cache applies; {@code cachedScan} is current when it does */
    private boolean refreshScanForTick() {
        Player currentPlayer = player.get();
        if (!serverSide.getAsBoolean() || currentPlayer == null) {
            return false;
        }
        long tick = currentPlayer.level().getGameTime();
        if (cachedScan == null || cachedScanTick != tick) {
            cachedScan = scanProviders();
            cachedScanTick = tick;
            cachedById = null;
            cachedSorted = null;
        }
        return true;
    }

    private static List<PatternContainer> sortedCopy(List<PatternContainer> scanned) {
        var sorted = new ArrayList<PatternContainer>(scanned.size());
        for (var provider : scanned) {
            if (provider.getTerminalGroup() != null) {
                sorted.add(provider);
            }
        }
        PatternProviderSorts.sortStable(sorted);
        return sorted;
    }

    /**
     * Hash the provider identity, display metadata and pattern contents without copying or serializing stacks.
     */
    long signature() {
        var providers = providers();
        long hash = 1469598103934665603L;
        hash = hash * 1099511628211L + providers.size();
        hash = hash * 1099511628211L + WcwtServerConfig.maxSyncedSlotsPerProvider();
        hash = hash * 1099511628211L + WcwtServerConfig.maxSyncedSlotsTotal();
        for (var provider : providers) {
            hash = hash * 1099511628211L + PatternProviderIds.idOf(provider);
            hash = hash * 1099511628211L + PatternProviderListPacket.providerMetadataHash(provider);
            InternalInventory inv = provider.getTerminalPatternInventory();
            if (inv == null) {
                hash = hash * 1099511628211L + 17L;
                continue;
            }
            hash = hash * 1099511628211L + inv.size();
            for (int i = 0; i < inv.size(); i++) {
                var stack = inv.getStackInSlot(i);
                if (stack.isEmpty()) {
                    continue;
                }
                hash = hash * 1099511628211L + i;
                hash = hash * 1099511628211L + stack.getCount();
                hash = hash * 1099511628211L + ItemStack.hashItemAndComponents(stack);
            }
        }
        return hash;
    }

    MatrixUploadResult uploadToMatrix(ItemStack encodedPattern) {
        if (!(player.get() instanceof ServerPlayer serverPlayer)
                || encodedPattern.isEmpty()
                || !PatternDetailsHelper.isEncodedPattern(encodedPattern)) {
            return MatrixUploadResult.FAILURE;
        }

        ItemStack uploadStack = PatternUploadMetadata.copyWithoutUploadData(encodedPattern);

        var currentGrid = grid.get();
        if (currentGrid == null) {
            return MatrixUploadResult.FAILURE;
        }

        var diskMatrices = new ArrayList<PatternContainer>();
        WcwtAutoUploadSystems systems = craftingUploadSystems(currentGrid, uploadStack, serverPlayer, diskMatrices);
        DiskUpload previous = lastDiskUpload;
        MatrixUploadResult result = systems.uploadIfUnique(
                () -> uploadToOnlyCraftingSystem(uploadStack, serverPlayer, currentGrid, diskMatrices),
                MatrixUploadResult.FAILURE, MatrixUploadResult.AMBIGUOUS);
        if (result.state() == MatrixUploadState.UPLOADED && lastDiskUpload == previous) {
            lastDiskUpload = null;
        }
        return result;
    }

    private WcwtAutoUploadSystems craftingUploadSystems(IGrid currentGrid, ItemStack pattern, ServerPlayer player,
                                                       List<PatternContainer> diskMatrices) {
        var systems = new WcwtAutoUploadSystems();
        boolean tianshuCrafting = false;
        try {
            tianshuCrafting = LightningTechCraftingUploadCompat.isCraftingPattern(pattern, player.level());
        } catch (Throwable ignored) {
            systems.markUncertain();
        }
        // EAEP also uploads to hidden matrix inventories, so terminal visibility must not hide ambiguity.
        try {
            for (var machineClass : currentGrid.getMachineClasses()) {
                if (!PatternContainer.class.isAssignableFrom(machineClass)) {
                    continue;
                }
                Class<? extends PatternContainer> containerClass = machineClass.asSubclass(PatternContainer.class);
                var activeProviders = currentGrid.getActiveMachines(containerClass);
                for (var provider : currentGrid.getMachines(containerClass)) {
                    if (provider == null) {
                        continue;
                    }
                    var inventory = provider.getTerminalPatternInventory();
                    if (inventory == null || (inventory.size() == 0 && !PatternDiskUploadCompat.supports(inventory))) {
                        continue;
                    }
                    if (tianshuCrafting && activeProviders.contains(provider)) {
                        try {
                            if (LightningTechCraftingUploadCompat.isTianshuCraftingArray(provider)) {
                                Object system = LightningTechCraftingUploadCompat.craftingArraySystem(provider);
                                if (system == null) {
                                    systems.markUncertain();
                                } else {
                                    systems.add(system);
                                }
                            }
                        } catch (Throwable ignored) {
                            systems.markUncertain();
                        }
                    }
                    try {
                        if (activeProviders.contains(provider) && NeoEcoApiCompat.isEcoPatternProvider(provider)) {
                            // The service exists even without a bus: only count it once a real bus is found.
                            Object system = NeoEcoApiCompat.patternStorageSystem(currentGrid);
                            if (system == null) {
                                systems.markUncertain();
                            } else {
                                systems.add(system);
                            }
                        }
                    } catch (Throwable ignored) {
                        systems.markUncertain();
                    }
                    try {
                        Object matrix = ExtendedAePlusMatrixUploadCompat.assemblerMatrixSystem(provider);
                        if (matrix != null && PatternDiskUploadCompat.supports(inventory)) {
                            if (activeProviders.contains(provider)) {
                                diskMatrices.add(provider);
                                systems.add(matrix);
                            }
                        } else {
                            systems.add(matrix);
                        }
                    } catch (Throwable ignored) {
                        systems.markUncertain();
                    }
                }
            }
        } catch (Throwable ignored) {
            systems.markUncertain();
        }
        return systems;
    }

    private MatrixUploadResult uploadToOnlyCraftingSystem(ItemStack uploadStack, ServerPlayer serverPlayer,
                                                          IGrid currentGrid, List<PatternContainer> diskMatrices) {
        try {
            MatrixUploadResult tianshuUpload = uploadToTianshuCraftingArray(uploadStack, serverPlayer);
            if (tianshuUpload.state() != MatrixUploadState.FAILURE) {
                return tianshuUpload;
            }
        } catch (Throwable ignored) {
        }
        try {
            EcoUploadDuplicateResult ecoDuplicate = findEcoDuplicatePattern(uploadStack);
            if (ecoDuplicate.duplicate()) {
                serverPlayer.sendSystemMessage(Component.translatable("message.wcwt.eco_pattern_duplicate"));
                return duplicateResult(uploadStack);
            }
            if (NeoEcoApiCompat.uploadPatternToEcoStorage(currentGrid, uploadStack.copy())) {
                serverPlayer.sendSystemMessage(Component.translatable("message.wcwt.eco_pattern_uploaded"));
                return findEcoUploadResult(uploadStack);
            }
        } catch (Throwable ignored) {
        }
        for (var provider : diskMatrices) {
            var inventory = provider.getTerminalPatternInventory();
            if (findMatchingPatternSlot(provider, uploadStack) >= 0) {
                serverPlayer.sendSystemMessage(Component.translatable("extendedae_plus.message.matrix.duplicate"));
                return duplicateResult(uploadStack);
            }
            if (PatternDiskUploadCompat.insert(inventory, uploadStack).isEmpty()) {
                int slot = findMatchingPatternSlot(provider, uploadStack);
                rememberDiskUpload(serverPlayer, provider, slot);
                return MatrixUploadResult.uploaded(PatternProviderIds.idOf(provider), slot);
            }
        }
        if (!diskMatrices.isEmpty()) {
            return MatrixUploadResult.FAILURE;
        }
        try {
            if (assemblerMatrixContainsPattern(uploadStack)) {
                serverPlayer.sendSystemMessage(Component.translatable("extendedae_plus.message.matrix.duplicate"));
                return duplicateResult(uploadStack);
            }
            if (ExtendedAePlusMatrixUploadCompat.uploadPatternToMatrix(serverPlayer, uploadStack.copy(), currentGrid)) {
                return findMatrixUploadResult(uploadStack);
            }
        } catch (Throwable ignored) {
        }
        return MatrixUploadResult.FAILURE;
    }

    /** Nothing was inserted for a duplicate, so the blank pattern spent on encoding is handed back. */
    private MatrixUploadResult duplicateResult(ItemStack encodedPattern) {
        return returnBlankPatterns.test(encodedPattern.getCount())
                ? MatrixUploadResult.DUPLICATE_RETURNED
                : MatrixUploadResult.DUPLICATE_ABORTED;
    }

    UploadAttemptResult uploadToMatchingProvider(ItemStack encodedPattern, @Nullable String searchText,
                                                 List<Component> localizedProviderMatches) {
        if (!PlusPresence.available() || !(player.get() instanceof ServerPlayer serverPlayer)) {
            return null;
        }
        ItemStack uploadStack = PatternUploadMetadata.copyWithoutUploadData(encodedPattern);
        PlusEncodingUpload.UniqueUploadResult result = PlusEncodingUpload.uploadUniqueMatch(
                serverPlayer, grid.get(), uploadStack, searchText, localizedProviderMatches, providers());
        if (DEBUG_PATTERN_UPLOAD) {
            WcwtMod.LOGGER.info("WCWT pattern upload debug: server unique upload query={}, status={}, providerName={}",
                    searchText, result.status(), result.providerName());
        }
        long providerId = -1L;
        int slot = -1;
        if (result.diskProvider() != null) {
            rememberDiskUpload(serverPlayer, result.diskProvider(), result.slot());
            providerId = PatternProviderIds.idOf(result.diskProvider());
            slot = result.slot();
        } else if (result.uploaded()) {
            lastDiskUpload = null;
            MatrixUploadResult located = findMatrixUploadResult(uploadStack);
            providerId = located.providerId();
            slot = result.slot() >= 0 ? result.slot() : located.slot();
        }
        return new UploadAttemptResult(result.status(), result.providerName(), providerId, slot);
    }

    private void rememberDiskUpload(ServerPlayer player, PatternContainer provider, int slot) {
        var inventory = provider.getTerminalPatternInventory();
        ItemStack pattern = inventory != null && slot >= 0 && slot < inventory.size()
                ? inventory.getStackInSlot(slot).copy() : ItemStack.EMPTY;
        lastDiskUpload = new DiskUpload(provider, inventory, slot, pattern);
        // 作废旧的 EAE+ 撤回记录。盘行会移动，不能把它写成普通供应器的槽位记录。
        try {
            PlusPatternUploadApi.recordProviderUpload(player, Long.MIN_VALUE, provider, Integer.MAX_VALUE);
        } catch (RuntimeException | LinkageError error) {
            WcwtMod.LOGGER.debug("Could not clear the previous ExtendedAE Plus upload record", error);
        }
    }

    boolean undoDiskUpload(ServerPlayer player) {
        DiskUpload upload = lastDiskUpload;
        if (upload == null) {
            return false;
        }
        var provider = upload.provider();
        var currentGrid = grid.get();
        if (currentGrid != null && currentGrid.getActiveMachines(provider.getClass()).contains(provider)
                && upload.inventory() != null && upload.slot() >= 0
                && provider.getTerminalPatternInventory() == upload.inventory()
                && !upload.pattern().isEmpty()
                && upload.slot() < upload.inventory().size()
                && ItemStack.matches(upload.inventory().getStackInSlot(upload.slot()), upload.pattern())) {
            ItemStack extracted = upload.inventory().extractItem(upload.slot(), 1, false);
            if (!extracted.isEmpty()) {
                lastDiskUpload = null;
                player.getInventory().placeItemBackInInventory(extracted, false);
                return true;
            }
        }
        player.displayClientMessage(Component.translatable("gui.wcwt.pattern_management.upload_failed"), true);
        return true;
    }

    private record DiskUpload(PatternContainer provider, @Nullable InternalInventory inventory, int slot, ItemStack pattern) {
    }

    private List<PatternContainer> scanProviders() {
        var currentGrid = grid.get();
        if (currentGrid == null) {
            return List.of();
        }

        var providers = new ArrayList<PatternContainer>();
        for (var machineClass : currentGrid.getMachineClasses()) {
            if (!PatternContainer.class.isAssignableFrom(machineClass)) {
                continue;
            }
            @SuppressWarnings("unchecked")
            Class<? extends PatternContainer> containerClass = (Class<? extends PatternContainer>) machineClass;
            for (var container : currentGrid.getActiveMachines(containerClass)) {
                if (container != null
                        && container.isVisibleInTerminal()) {
                    var inventory = container.getTerminalPatternInventory();
                    if (inventory != null && (inventory.size() > 0 || PatternDiskUploadCompat.supports(inventory))) {
                        providers.add(container);
                    }
                }
            }
        }
        return providers;
    }

    private EcoUploadDuplicateResult findEcoDuplicatePattern(ItemStack encodedPattern) {
        for (var provider : providers()) {
            if (!NeoEcoApiCompat.isEcoPatternProvider(provider)) {
                continue;
            }
            int duplicateSlot = findMatchingPatternSlot(provider, encodedPattern);
            if (duplicateSlot >= 0) {
                return new EcoUploadDuplicateResult(true, PatternProviderIds.idOf(provider), duplicateSlot, provider);
            }
        }
        return EcoUploadDuplicateResult.NONE;
    }

    private MatrixUploadResult uploadToTianshuCraftingArray(ItemStack encodedPattern, ServerPlayer serverPlayer) {
        if (!LightningTechCraftingUploadCompat.isAvailable()
                || !LightningTechCraftingUploadCompat.isCraftingPattern(encodedPattern, serverPlayer.level())) {
            return MatrixUploadResult.FAILURE;
        }
        PatternContainer target = null;
        for (var provider : providers()) {
            if (!LightningTechCraftingUploadCompat.isTianshuCraftingArray(provider)) {
                continue;
            }
            int duplicateSlot = LightningTechCraftingUploadCompat.findDuplicateSlot(
                    provider, encodedPattern, serverPlayer.level());
            if (duplicateSlot >= 0) {
                serverPlayer.sendSystemMessage(Component.translatable("message.wcwt.tianshu_pattern_duplicate"));
                return duplicateResult(encodedPattern);
            }
            if (target == null && LightningTechCraftingUploadCompat.insertCraftingPattern(provider, encodedPattern, true)) {
                target = provider;
            }
        }
        if (target == null || !LightningTechCraftingUploadCompat.insertCraftingPattern(target, encodedPattern, false)) {
            return MatrixUploadResult.FAILURE;
        }
        serverPlayer.sendSystemMessage(Component.translatable("message.wcwt.tianshu_pattern_uploaded"));
        int insertedSlot = findLastInsertedPatternSlot(target, encodedPattern);
        recordEaepProviderUpload(target, insertedSlot);
        return MatrixUploadResult.uploaded(PatternProviderIds.idOf(target), insertedSlot);
    }

    private MatrixUploadResult findEcoUploadResult(ItemStack encodedPattern) {
        for (var provider : providers()) {
            if (!NeoEcoApiCompat.isEcoPatternProvider(provider)) {
                continue;
            }
            int insertedSlot = findMatchingPatternSlot(provider, encodedPattern);
            if (insertedSlot >= 0) {
                recordEaepProviderUpload(provider, insertedSlot);
                return MatrixUploadResult.uploaded(PatternProviderIds.idOf(provider), insertedSlot);
            }
        }
        return MatrixUploadResult.UPLOADED;
    }

    private MatrixUploadResult findMatrixUploadResult(ItemStack encodedPattern) {
        for (var provider : providers()) {
            int insertedSlot = findLastInsertedPatternSlot(provider, encodedPattern);
            if (insertedSlot >= 0) {
                return MatrixUploadResult.uploaded(PatternProviderIds.idOf(provider), insertedSlot);
            }
        }
        return MatrixUploadResult.UPLOADED;
    }

    private boolean assemblerMatrixContainsPattern(ItemStack encodedPattern) {
        if (!ExtendedAePlusMatrixUploadCompat.isAssemblerMatrixAvailable()) {
            return false;
        }
        for (var provider : providers()) {
            if (ExtendedAePlusMatrixUploadCompat.isAssemblerMatrix(provider)
                    && findMatchingPatternSlot(provider, encodedPattern) >= 0) {
                return true;
            }
        }
        return false;
    }

    private void recordEaepProviderUpload(PatternContainer provider, int slot) {
        if (!PlusPresence.available() || slot < 0 || !(player.get() instanceof ServerPlayer serverPlayer)) {
            return;
        }
        PlusEncodingUpload.recordLastProviderUpload(serverPlayer, grid.get(), provider, slot);
    }

    private static int findLastInsertedPatternSlot(PatternContainer provider, ItemStack encodedPattern) {
        InternalInventory inv = provider.getTerminalPatternInventory();
        if (inv == null) {
            return -1;
        }
        for (int i = inv.size() - 1; i >= 0; i--) {
            var stack = inv.getStackInSlot(i);
            if (!stack.isEmpty() && PatternUploadMetadata.isSamePatternIgnoringUploadData(stack, encodedPattern)) {
                return i;
            }
        }
        return -1;
    }

    private static int findMatchingPatternSlot(PatternContainer provider, ItemStack encodedPattern) {
        InternalInventory inv = provider.getTerminalPatternInventory();
        if (inv == null) {
            return -1;
        }
        for (int i = 0; i < inv.size(); i++) {
            var stack = inv.getStackInSlot(i);
            if (!stack.isEmpty() && PatternUploadMetadata.isSamePatternIgnoringUploadData(stack, encodedPattern)) {
                return i;
            }
        }
        return -1;
    }

    private record EcoUploadDuplicateResult(boolean duplicate, long providerId, int slot,
                                            @Nullable PatternContainer provider) {
        private static final EcoUploadDuplicateResult NONE = new EcoUploadDuplicateResult(false, -1, -1, null);
    }

    record MatrixUploadResult(MatrixUploadState state, long providerId, int slot) {
        private static final MatrixUploadResult UPLOADED = new MatrixUploadResult(MatrixUploadState.UPLOADED, -1, -1);
        private static final MatrixUploadResult DUPLICATE_RETURNED =
                new MatrixUploadResult(MatrixUploadState.DUPLICATE_RETURNED, -1, -1);
        private static final MatrixUploadResult DUPLICATE_ABORTED =
                new MatrixUploadResult(MatrixUploadState.DUPLICATE_ABORTED, -1, -1);
        private static final MatrixUploadResult AMBIGUOUS = new MatrixUploadResult(MatrixUploadState.AMBIGUOUS, -1, -1);
        private static final MatrixUploadResult FAILURE = new MatrixUploadResult(MatrixUploadState.FAILURE, -1, -1);

        private static MatrixUploadResult uploaded(long providerId, int slot) {
            return new MatrixUploadResult(MatrixUploadState.UPLOADED, providerId, slot);
        }
    }

    enum MatrixUploadState {
        UPLOADED,
        DUPLICATE_RETURNED,
        DUPLICATE_ABORTED,
        AMBIGUOUS,
        FAILURE;

        boolean allowsProviderFallback() {
            return this == FAILURE;
        }
    }

    record UploadAttemptResult(PlusEncodingUpload.Status status, String providerName, long providerId, int slot) {
        boolean uploaded() {
            return status == PlusEncodingUpload.Status.UPLOADED;
        }
    }
}
