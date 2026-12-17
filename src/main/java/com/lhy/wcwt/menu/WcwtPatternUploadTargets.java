package com.lhy.wcwt.menu;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.inventories.InternalInventory;
import appeng.api.networking.IGrid;
import appeng.helpers.patternprovider.PatternContainer;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.compat.CompatErrors;
import com.lhy.wcwt.compat.ExtendedAePlusMatrixUploadCompat;
import com.lhy.wcwt.compat.LightningTechCraftingUploadCompat;
import com.lhy.wcwt.compat.NeoEcoApiCompat;
import com.lhy.wcwt.compat.plus.PlusEncodingUpload;
import com.lhy.wcwt.compat.plus.PlusPresence;
import com.lhy.wcwt.util.PatternProviderIds;
import com.lhy.wcwt.util.PatternUploadMetadata;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.IntPredicate;
import java.util.function.Supplier;

/**
 * Uploads a freshly encoded pattern to a pattern provider of the terminal's network: Lightning Tech's Tianshu array,
 * ECO storage, the ExtendedAE Plus assembler matrix, or a uniquely matching provider.
 */
final class WcwtPatternUploadTargets {
    private static final boolean DEBUG_PATTERN_UPLOAD = Boolean.getBoolean("wcwt.debug.patternUpload");

    private final Supplier<@Nullable IGrid> grid;
    private final Supplier<Player> player;
    private final NetworkPatternProviders providers;
    private final IntPredicate returnBlankPatterns;

    WcwtPatternUploadTargets(Supplier<@Nullable IGrid> grid, Supplier<Player> player, NetworkPatternProviders providers,
                             IntPredicate returnBlankPatterns) {
        this.grid = grid;
        this.player = player;
        this.providers = providers;
        this.returnBlankPatterns = returnBlankPatterns;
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

        WcwtAutoUploadSystems systems = craftingUploadSystems(currentGrid, uploadStack, serverPlayer);
        return systems.uploadIfUnique(() -> uploadToOnlyCraftingSystem(uploadStack, serverPlayer, currentGrid),
                MatrixUploadResult.FAILURE, MatrixUploadResult.AMBIGUOUS);
    }

    private WcwtAutoUploadSystems craftingUploadSystems(IGrid currentGrid, ItemStack pattern, ServerPlayer player) {
        var systems = new WcwtAutoUploadSystems();
        boolean tianshuCrafting = false;
        try {
            tianshuCrafting = LightningTechCraftingUploadCompat.isCraftingPattern(pattern, player.level());
        } catch (Throwable e) {
            CompatErrors.report("check a pattern with AE2 Lightning Tech", e);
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
                    if (inventory == null || inventory.size() == 0) {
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
                        } catch (Throwable e) {
                            CompatErrors.report("find the Tianshu arrays of the network", e);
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
                    } catch (Throwable e) {
                        CompatErrors.report("find the ECO pattern storage of the network", e);
                        systems.markUncertain();
                    }
                    try {
                        systems.add(ExtendedAePlusMatrixUploadCompat.assemblerMatrixSystem(provider));
                    } catch (Throwable e) {
                        CompatErrors.report("find the assembler matrices of the network", e);
                        systems.markUncertain();
                    }
                }
            }
        } catch (Throwable e) {
            CompatErrors.report("look for pattern storages on the network", e);
            systems.markUncertain();
        }
        return systems;
    }

    private MatrixUploadResult uploadToOnlyCraftingSystem(ItemStack uploadStack, ServerPlayer serverPlayer,
                                                          IGrid currentGrid) {
        var result = tryUpload("upload a pattern to a Tianshu array",
                () -> uploadToTianshuCraftingArray(uploadStack, serverPlayer));
        if (result == MatrixUploadResult.FAILURE) {
            result = tryUpload("upload a pattern to the ECO pattern storage",
                    () -> uploadToEcoStorage(uploadStack, serverPlayer, currentGrid));
        }
        if (result == MatrixUploadResult.FAILURE) {
            result = tryUpload("upload a pattern to an assembler matrix",
                    () -> uploadToAssemblerMatrix(uploadStack, serverPlayer, currentGrid));
        }
        return result;
    }

    /** An integration that fails must not keep the pattern from the next one. */
    private static MatrixUploadResult tryUpload(String action, Supplier<MatrixUploadResult> upload) {
        try {
            return upload.get();
        } catch (Throwable e) {
            CompatErrors.report(action, e);
            return MatrixUploadResult.FAILURE;
        }
    }

    /**
     * The pattern is stored already and only its place is still looked up. A failure here must not make the upload
     * look like one that did not happen, because the player would then keep a second copy of the pattern.
     */
    private static MatrixUploadResult locate(Supplier<MatrixUploadResult> lookup) {
        try {
            return lookup.get();
        } catch (Throwable e) {
            CompatErrors.report("find an uploaded pattern", e);
            return MatrixUploadResult.UPLOADED;
        }
    }

    private MatrixUploadResult uploadToEcoStorage(ItemStack uploadStack, ServerPlayer serverPlayer,
                                                  IGrid currentGrid) {
        if (ecoStorageContainsPattern(uploadStack)) {
            serverPlayer.sendSystemMessage(Component.translatable("message.wcwt.eco_pattern_duplicate"));
            return duplicateResult(uploadStack);
        }
        if (!NeoEcoApiCompat.uploadPatternToEcoStorage(currentGrid, uploadStack.copy())) {
            return MatrixUploadResult.FAILURE;
        }
        serverPlayer.sendSystemMessage(Component.translatable("message.wcwt.eco_pattern_uploaded"));
        return locate(() -> findEcoUploadResult(uploadStack));
    }

    private MatrixUploadResult uploadToAssemblerMatrix(ItemStack uploadStack, ServerPlayer serverPlayer,
                                                       IGrid currentGrid) {
        if (assemblerMatrixContainsPattern(uploadStack)) {
            serverPlayer.sendSystemMessage(Component.translatable("extendedae_plus.message.matrix.duplicate"));
            return duplicateResult(uploadStack);
        }
        return ExtendedAePlusMatrixUploadCompat.uploadPatternToMatrix(serverPlayer, uploadStack.copy(), currentGrid)
                ? locate(() -> findMatrixUploadResult(uploadStack)) : MatrixUploadResult.FAILURE;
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
                serverPlayer, grid.get(), uploadStack, searchText, localizedProviderMatches);
        if (DEBUG_PATTERN_UPLOAD) {
            WcwtMod.LOGGER.info("WCWT pattern upload debug: server unique upload query={}, status={}, providerName={}",
                    searchText, result.status(), result.providerName());
        }
        long providerId = -1L;
        int slot = -1;
        if (result.uploaded()) {
            MatrixUploadResult located = locate(() -> findMatrixUploadResult(uploadStack));
            providerId = located.providerId();
            slot = result.slot() >= 0 ? result.slot() : located.slot();
        }
        return new UploadAttemptResult(result.status(), result.providerName(), providerId, slot);
    }

    private boolean ecoStorageContainsPattern(ItemStack encodedPattern) {
        for (var provider : providers.sorted()) {
            if (NeoEcoApiCompat.isEcoPatternProvider(provider)
                    && findMatchingPatternSlot(provider, encodedPattern) >= 0) {
                return true;
            }
        }
        return false;
    }

    private MatrixUploadResult uploadToTianshuCraftingArray(ItemStack encodedPattern, ServerPlayer serverPlayer) {
        if (!LightningTechCraftingUploadCompat.isAvailable()
                || !LightningTechCraftingUploadCompat.isCraftingPattern(encodedPattern, serverPlayer.level())) {
            return MatrixUploadResult.FAILURE;
        }
        PatternContainer target = null;
        for (var provider : providers.sorted()) {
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
        var filled = target;
        return locate(() -> {
            int insertedSlot = findLastInsertedPatternSlot(filled, encodedPattern);
            recordEaepProviderUpload(filled, insertedSlot);
            return MatrixUploadResult.uploaded(PatternProviderIds.idOf(filled), insertedSlot);
        });
    }

    private MatrixUploadResult findEcoUploadResult(ItemStack encodedPattern) {
        for (var provider : providers.sorted()) {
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
        for (var provider : providers.sorted()) {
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
        for (var provider : providers.sorted()) {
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
