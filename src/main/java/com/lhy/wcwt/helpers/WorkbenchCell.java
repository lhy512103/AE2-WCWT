package com.lhy.wcwt.helpers;

import appeng.api.config.CopyMode;
import appeng.api.inventories.InternalInventory;
import appeng.api.storage.cells.ICellWorkbenchItem;
import appeng.api.upgrades.IUpgradeInventory;
import appeng.api.upgrades.UpgradeInventories;
import appeng.helpers.externalstorage.GenericStackInv;
import appeng.util.ConfigInventory;
import com.lhy.wcwt.init.ModComponents;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The storage cell in the cell workbench of the terminal. Like in AE2's workbench, the filter that is shown can stay
 * when the cell is taken out and is then copied to the next cell without one.
 */
public final class WorkbenchCell {
    private static final int FILTER_SIZE = 63;

    private final InternalInventory inventory;
    private final boolean clientSide;
    private final GenericStackInv filter = new GenericStackInv(this::writeFilterToCell,
            GenericStackInv.Mode.CONFIG_TYPES, FILTER_SIZE);
    private CopyMode copyMode = CopyMode.CLEAR_ON_REMOVE;
    private boolean copying;

    /** The cell that the two inventories below belong to. They are stored on the stack itself. */
    private ItemStack cell = ItemStack.EMPTY;
    private @Nullable ConfigInventory cellFilter;
    private IUpgradeInventory cellUpgrades = UpgradeInventories.empty();

    WorkbenchCell(TerminalData data, boolean clientSide) {
        this.clientSide = clientSide;
        inventory = data.inventory(ModComponents.STORAGE_CELL_INV.get(), 1, this::update);
    }

    public InternalInventory inventory() {
        return inventory;
    }

    /** Notices another cell, however it got there. */
    private void update() {
        var current = inventory.getStackInSlot(0);
        if (current == cell) {
            return;
        }
        cell = current;
        cellFilter = null;
        cellUpgrades = UpgradeInventories.empty();
        if (current.getItem() instanceof ICellWorkbenchItem item) {
            // Cells of other mods may have neither.
            cellFilter = item.getConfigInventory(current);
            var upgrades = item.getUpgrades(current);
            if (upgrades != null) {
                cellUpgrades = upgrades;
            }
        }
        // The server tells the client what a cell contains.
        if (clientSide) {
            return;
        }
        if (cellFilter == null) {
            if (copyMode == CopyMode.CLEAR_ON_REMOVE) {
                filter.clear();
            }
        } else if (cellFilter.isEmpty()) {
            writeFilterToCell();
        } else {
            readFilterFromCell();
        }
    }

    /** The filter that is shown. Changes also apply to the cell. */
    public GenericStackInv filter() {
        update();
        return filter;
    }

    /** The filter of the cell itself, which knows what the cell accepts. */
    @Nullable
    public ConfigInventory cellFilter() {
        update();
        return cellFilter;
    }

    public IUpgradeInventory upgrades() {
        update();
        return cellUpgrades;
    }

    public void setCopyMode(CopyMode mode) {
        update();
        copyMode = mode;
        if (cellFilter == null && mode == CopyMode.CLEAR_ON_REMOVE) {
            filter.clear();
        }
    }

    private void writeFilterToCell() {
        if (cellFilter != null && !copying) {
            copying = true;
            try {
                copy(filter, cellFilter);
            } finally {
                copying = false;
            }
            // The cell may not accept everything.
            readFilterFromCell();
        }
    }

    public void readFilterFromCell() {
        if (cellFilter != null && !copying) {
            copying = true;
            try {
                copy(cellFilter, filter);
            } finally {
                copying = false;
            }
        }
    }

    /** The cell keeps filter and upgrades on its own stack, so the terminal does not notice these changes by itself. */
    public void save() {
        inventory.setItemDirect(0, inventory.getStackInSlot(0));
    }

    private static void copy(GenericStackInv from, GenericStackInv to) {
        to.beginBatch();
        try {
            for (int slot = 0; slot < to.size(); slot++) {
                var stack = slot < from.size() ? from.getStack(slot) : null;
                to.setStack(slot, stack != null && to.isAllowedIn(slot, stack.what()) ? stack : null);
            }
        } finally {
            to.endBatch();
        }
    }
}
