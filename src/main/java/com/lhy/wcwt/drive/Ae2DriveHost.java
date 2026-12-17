package com.lhy.wcwt.drive;

import appeng.api.storage.cells.CellState;
import appeng.api.storage.cells.ICellWorkbenchItem;
import appeng.api.storage.cells.StorageCell;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.me.cells.BasicCellInventory;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Nameable;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** An ME Drive or a block entity derived from it. */
final class Ae2DriveHost implements DriveHost {
    private final DriveBlockEntity drive;

    Ae2DriveHost(DriveBlockEntity drive) {
        this.drive = drive;
    }

    @Override
    public long pos() {
        return drive.getBlockPos().asLong();
    }

    @Override
    public BlockPos blockPos() {
        return drive.getBlockPos();
    }

    @Override
    public @Nullable Level level() {
        return drive.getLevel();
    }

    @Override
    public int totalSlots() {
        return Math.max(0, drive.getCellCount());
    }

    @Override
    public int priority() {
        return drive.getPriority();
    }

    @Override
    public void setPriority(int priority) {
        drive.setPriority(priority);
    }

    @Override
    public String customName() {
        Component custom = drive.getCustomName();
        if (custom == null && drive instanceof Nameable nameable) {
            custom = nameable.getCustomName();
        }
        return custom != null ? custom.getString() : "";
    }

    @Override
    public Component displayName() {
        String custom = customName();
        if (!custom.isEmpty()) {
            return Component.literal(custom);
        }
        return drive.getBlockState().getBlock().getName();
    }

    @Override
    public ItemStack blockIcon() {
        var item = drive.getBlockState().getBlock().asItem();
        return item != null ? item.getDefaultInstance() : AEBlocks.DRIVE.stack();
    }

    @Override
    public ItemStack getCellStack(int slot) {
        if (slot < 0 || slot >= drive.getCellCount()) {
            return ItemStack.EMPTY;
        }
        var cellInv = drive.getOriginalCellInventory(slot);
        if (cellInv != null) {
            cellInv.persist();
        }
        return drive.getInternalInventory().getStackInSlot(slot);
    }

    @Override
    public CellState getCellState(int slot) {
        return drive.getCellStatus(slot);
    }

    @Override
    public @Nullable StorageCell getCellInventory(int slot) {
        return drive.getOriginalCellInventory(slot);
    }

    @Override
    public CellStats getCellStats(int slot) {
        var cellInv = drive.getOriginalCellInventory(slot);
        if (cellInv instanceof BasicCellInventory basic) {
            return new CellStats(basic.getUsedBytes(), basic.getTotalBytes(),
                    basic.getStoredItemTypes(), basic.getTotalItemTypes(), false);
        }
        var stack = drive.getInternalInventory().getStackInSlot(slot);
        if (stack.isEmpty()) {
            return CellStats.EMPTY;
        }
        boolean infiniteFull = DriveHosts.isInfiniteOrFullState(stack, drive.getCellStatus(slot));
        return new CellStats(0, 0, 0, 0, infiniteFull);
    }

    @Override
    public void clickCell(ServerPlayer player, AbstractContainerMenu menu, int slot, boolean shift) {
        var inv = drive.getInternalInventory();
        var carried = menu.getCarried();
        var inSlot = inv.getStackInSlot(slot);
        if (carried.isEmpty()) {
            if (inSlot.isEmpty()) {
                return;
            }
            var taken = inv.extractItem(slot, 1, false);
            if (taken.isEmpty()) {
                return;
            }
            if (shift) {
                if (!player.getInventory().add(taken)) {
                    var back = inv.insertItem(slot, taken, false);
                    if (!back.isEmpty()) {
                        menu.setCarried(back);
                    }
                }
            } else {
                menu.setCarried(taken);
            }
        } else {
            if (!inv.isItemValid(slot, carried.copyWithCount(1))) {
                return;
            }
            if (inSlot.isEmpty()) {
                var remainder = inv.insertItem(slot, carried.copyWithCount(1), false);
                if (remainder.isEmpty()) {
                    carried.shrink(1);
                    menu.setCarried(carried.isEmpty() ? ItemStack.EMPTY : carried);
                }
            } else if (carried.getCount() == 1) {
                var taken = inv.extractItem(slot, 1, false);
                if (taken.isEmpty()) {
                    return;
                }
                var remainder = inv.insertItem(slot, carried, false);
                if (remainder.isEmpty()) {
                    menu.setCarried(taken);
                } else {
                    inv.insertItem(slot, taken, false);
                }
            }
        }
    }

    @Override
    public boolean tryInsertCell(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        var inv = drive.getInternalInventory();
        ItemStack single = stack.copyWithCount(1);
        int slots = drive.getCellCount();
        for (int slot = 0; slot < slots; slot++) {
            if (!inv.getStackInSlot(slot).isEmpty()) {
                continue;
            }
            if (!inv.isItemValid(slot, single)) {
                continue;
            }
            ItemStack remainder = inv.insertItem(slot, single, false);
            if (remainder.isEmpty()) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean editCell(int slot, CellEdit edit) {
        var inv = drive.getInternalInventory();
        var cellInv = drive.getOriginalCellInventory(slot);
        if (cellInv != null) {
            cellInv.persist();
        }
        var current = inv.getStackInSlot(slot);
        if (!DriveHosts.isWorkbenchEditable(current) || !(current.getItem() instanceof ICellWorkbenchItem cwi)) {
            return false;
        }
        var copy = current.copy();
        if (edit.apply(copy, cwi)) {
            inv.setItemDirect(slot, copy);
            return true;
        }
        return false;
    }
}
