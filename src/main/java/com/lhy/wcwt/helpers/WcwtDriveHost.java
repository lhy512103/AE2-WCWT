package com.lhy.wcwt.helpers;

import appeng.api.storage.cells.CellState;
import appeng.api.storage.cells.ICellWorkbenchItem;
import appeng.api.storage.cells.StorageCell;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Abstraction over a storage drive host on an AE2 grid (vanilla AE2 {@code DriveBlockEntity} or
 * optional Neo ECO AE {@code ECOStorageSystemBlockEntity}).
 */
public interface WcwtDriveHost {
    @FunctionalInterface
    interface CellEdit {
        boolean apply(ItemStack stack, ICellWorkbenchItem cwi);
    }

    record CellStats(long usedBytes, long totalBytes, long usedTypes, long totalTypes, boolean infiniteFull) {
        public static final CellStats EMPTY = new CellStats(0, 0, 0, 0, false);
    }

    long pos();

    BlockPos blockPos();

    @Nullable
    Level level();

    int totalSlots();

    int priority();

    void setPriority(int priority);

    /** Custom name (from Quartz Cutting Knife / Anvil), or empty string if unnamed. */
    String customName();

    Component displayName();

    ItemStack blockIcon();

    default boolean isEcoDrive() {
        return false;
    }

    /** Flushes deferred cell persistence and returns a live/copy ItemStack for the given global slot. */
    ItemStack getCellStack(int slot);

    CellState getCellState(int slot);

    @Nullable
    StorageCell getCellInventory(int slot);

    CellStats getCellStats(int slot);

    void clickCell(ServerPlayer player, AbstractContainerMenu menu, int slot, boolean shift);

    /** Attempts to insert one cell from {@code stack} into the first compatible empty slot; shrinks stack on success. */
    boolean tryInsertCell(ItemStack stack);

    boolean editCell(int slot, CellEdit edit);
}
