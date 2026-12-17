package com.lhy.wcwt.menu;

import appeng.api.config.CopyMode;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.ICellWorkbenchItem;
import appeng.menu.slot.OptionalRestrictedInputSlot;
import appeng.menu.slot.RestrictedInputSlot;
import appeng.util.ConfigInventory;
import appeng.util.inv.SupplierInternalInventory;
import com.lhy.wcwt.compat.WcwtMegaCellsCompat;
import com.lhy.wcwt.helpers.WirelessComprehensiveWorkTerminalMenuHost;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The cell workbench in the advanced coding panel. The filter of the cell is not made of slots: hidden slots would
 * swallow clicks, so the panel draws it and sends changes itself. Clients read it from the synced cell item.
 */
final class CellWorkbench {
    /** Like AE2's cell workbench. */
    private static final int MAX_FILTER_SIZE = 63;

    private final WirelessComprehensiveWorkTerminalMenu menu;
    private final WirelessComprehensiveWorkTerminalMenuHost host;
    private final Slot cellSlot;
    private CopyMode copyMode = CopyMode.CLEAR_ON_REMOVE;

    /** The filter of the cell item that was last looked at; the panel asks for it many times per frame. */
    private ItemStack filterOwner = ItemStack.EMPTY;
    private @Nullable ConfigInventory filter;

    CellWorkbench(WirelessComprehensiveWorkTerminalMenu menu, WirelessComprehensiveWorkTerminalMenuHost host) {
        this.menu = menu;
        this.host = host;
        cellSlot = menu.addWorkspaceSlot(new RestrictedInputSlot(RestrictedInputSlot.PlacableItemType.WORKBENCH_CELL,
                host.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_STORAGE_CELL), 0),
                WcwtSlotSemantics.WCWT_STORAGE_CELL);
        // Another cell has another upgrade inventory.
        var upgrades = new SupplierInternalInventory<>(host::getCellUpgrades);
        for (int i = 0; i < WirelessComprehensiveWorkTerminalMenu.CELL_UPGRADE_SLOTS; i++) {
            menu.addWorkspaceSlot(new OptionalRestrictedInputSlot(RestrictedInputSlot.PlacableItemType.UPGRADES,
                    upgrades, menu, i, i, menu.getPlayerInventory()), WcwtSlotSemantics.WCWT_CELL_UPGRADE);
        }
    }

    void syncOptions() {
        menu.sync(() -> copyMode.ordinal(), value -> copyMode = value >= 0 && value < CopyMode.values().length
                ? CopyMode.values()[value] : CopyMode.CLEAR_ON_REMOVE);
    }

    CopyMode copyMode() {
        return copyMode;
    }

    void toggleCopyMode() {
        copyMode = copyMode == CopyMode.CLEAR_ON_REMOVE ? CopyMode.KEEP_ON_REMOVE : CopyMode.CLEAR_ON_REMOVE;
        host.setCellCopyMode(copyMode);
        menu.broadcastChanges();
    }

    private boolean hasCell() {
        return cellSlot.getItem().getItem() instanceof ICellWorkbenchItem;
    }

    /** Read-only; changes go through the host. Cells of other mods may have no filter. */
    @Nullable
    private ConfigInventory filter() {
        var stack = cellSlot.getItem();
        if (!ItemStack.matches(stack, filterOwner)) {
            filterOwner = stack.copy();
            filter = stack.getItem() instanceof ICellWorkbenchItem cell ? cell.getConfigInventory(stack) : null;
        }
        return filter;
    }

    /** Without a cell there is only something to show if the filter is kept for the next one. */
    int filterSize() {
        var filter = filter();
        if (hasCell()) {
            return filter == null ? 0 : filter.size();
        }
        return copyMode == CopyMode.KEEP_ON_REMOVE ? MAX_FILTER_SIZE : 0;
    }

    @Nullable
    GenericStack filterStack(int slot) {
        var filter = filter();
        return filter != null && slot >= 0 && slot < filter.size() ? filter.getStack(slot) : null;
    }

    boolean accepts(int slot, @Nullable AEKey key) {
        if (key == null) {
            return true;
        }
        var filter = filter();
        return filter != null && slot >= 0 && slot < filter.size() && filter.isAllowedIn(slot, key);
    }

    void setFilter(int slot, @Nullable AEKey key) {
        var config = host.getActualCellConfig();
        if (config == null || slot < 0 || slot >= config.size() || key != null && !config.isAllowedIn(slot, key)) {
            return;
        }
        config.setStack(slot, key == null ? null : new GenericStack(key, 0));
        host.syncCellConfigMirrorFromActual();
        save();
    }

    void clearFilter() {
        host.getConfig().clear();
        save();
    }

    /** Filters the cell to what it contains. */
    void partition() {
        if (!hasCell()) {
            return;
        }
        var config = host.getConfig();
        var contents = StorageCells.getCellInventory(cellSlot.getItem(), null);
        config.beginBatch();
        try {
            int slot = 0;
            if (contents != null) {
                for (var entry : contents.getAvailableStacks()) {
                    if (slot == config.size()) {
                        break;
                    }
                    config.setStack(slot++, new GenericStack(entry.getKey(), 0));
                }
            }
            while (slot < config.size()) {
                config.setStack(slot++, null);
            }
        } finally {
            config.endBatch();
        }
        save();
    }

    /** Chooses the most compressed form that a bulk cell of MEGA Cells hands out. */
    void switchCompression(boolean moreCompressed) {
        if (cellSlot.hasItem() && WcwtMegaCellsCompat.switchCompressionCutoff(cellSlot.getItem(), moreCompressed)) {
            save();
        }
    }

    void save() {
        host.persistStorageCellItem();
        menu.broadcastChanges();
    }
}
