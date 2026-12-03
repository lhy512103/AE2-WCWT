package com.lhy.wcwt.compat.neoeco;

import appeng.api.networking.IGrid;
import appeng.api.storage.cells.CellState;
import appeng.api.storage.cells.ICellWorkbenchItem;
import appeng.api.storage.cells.StorageCell;
import appeng.blockentity.AEBaseBlockEntity;
import cn.dancingsnow.neoecoae.api.storage.IECOCellWorkbenchDrive;
import cn.dancingsnow.neoecoae.api.storage.IECOConfigurableCellHost;
import cn.dancingsnow.neoecoae.api.storage.IECOStorageCell;
import cn.dancingsnow.neoecoae.api.storage.IECOStoragePriorityHost;
import com.lhy.wcwt.helpers.WcwtDriveHost;
import com.lhy.wcwt.helpers.WcwtDriveSession;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Nameable;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;

/**
 * Optional compatibility bridge for Neo ECO AE storage subsystems in the WCWT drive panel.
 * Uses Neo ECO AE's public {@code cn.dancingsnow.neoecoae.api.storage.*} interfaces directly inside a lazy
 * nested class guarded by {@link #isLoaded()}, avoiding both reflection and any compile-time LDLib2 coupling.
 */
public final class NeoEcoDriveCompat {
    private static final String MOD_ID = "neoecoae";

    private NeoEcoDriveCompat() {
    }

    public static boolean isLoaded() {
        return ModList.get().isLoaded(MOD_ID);
    }

    public static void collectHosts(IGrid grid, List<WcwtDriveHost> out, Set<Long> seenPositions) {
        if (!isLoaded()) {
            return;
        }
        Impl.collectHosts(grid, out, seenPositions);
    }

    @Nullable
    public static WcwtDriveHost findHost(IGrid grid, long pos) {
        if (!isLoaded()) {
            return null;
        }
        return Impl.findHost(grid, pos);
    }

    private static final class Impl {
        private Impl() {
        }

        private static void collectHosts(IGrid grid, List<WcwtDriveHost> out, Set<Long> seenPositions) {
            for (var machineClass : grid.getMachineClasses()) {
                if (!IECOConfigurableCellHost.class.isAssignableFrom(machineClass)) {
                    continue;
                }
                for (var node : grid.getMachineNodes(machineClass)) {
                    if (node.getOwner() instanceof IECOConfigurableCellHost host && isEligible(host)) {
                        BlockEntity be = host.getCellWorkbenchBlockEntity();
                        if (be != null && seenPositions.add(be.getBlockPos().asLong())) {
                            out.add(new EcoStorageHost(host, be));
                        }
                    }
                }
            }
        }

        @Nullable
        private static WcwtDriveHost findHost(IGrid grid, long pos) {
            for (var machineClass : grid.getMachineClasses()) {
                if (!IECOConfigurableCellHost.class.isAssignableFrom(machineClass)) {
                    continue;
                }
                for (var node : grid.getMachineNodes(machineClass)) {
                    if (node.getOwner() instanceof IECOConfigurableCellHost host && isEligible(host)) {
                        BlockEntity be = host.getCellWorkbenchBlockEntity();
                        if (be != null && be.getBlockPos().asLong() == pos) {
                            return new EcoStorageHost(host, be);
                        }
                    }
                }
            }
            return null;
        }

        private static boolean isEligible(IECOConfigurableCellHost host) {
            BlockEntity be = host.getCellWorkbenchBlockEntity();
            return be != null && !be.isRemoved() && host.isFormed()
                    && !host.getStorageDrivesForIntegration().isEmpty();
        }
    }

    private static final class EcoStorageHost implements WcwtDriveHost {
        private final IECOConfigurableCellHost host;
        private final BlockEntity controller;
        private final List<? extends IECOCellWorkbenchDrive> drives;

        private EcoStorageHost(IECOConfigurableCellHost host, BlockEntity controller) {
            this.host = host;
            this.controller = controller;
            this.drives = host.getStorageDrivesForIntegration();
        }

        @Nullable
        private IECOCellWorkbenchDrive driveAt(int slot) {
            if (slot < 0 || slot >= drives.size()) {
                return null;
            }
            IECOCellWorkbenchDrive drive = drives.get(slot);
            return drive != null && !drive.isRemoved() ? drive : null;
        }

        private static ItemStack nonNullStack(@Nullable ItemStack stack) {
            return stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack;
        }

        @Override
        public long pos() {
            return controller.getBlockPos().asLong();
        }

        @Override
        public BlockPos blockPos() {
            return controller.getBlockPos();
        }

        @Override
        public @Nullable Level level() {
            return controller.getLevel();
        }

        @Override
        public int totalSlots() {
            return drives.size();
        }

        @Override
        public int priority() {
            return host instanceof IECOStoragePriorityHost prio ? prio.getStoragePriority() : 0;
        }

        @Override
        public void setPriority(int priority) {
            if (host instanceof IECOStoragePriorityHost prio) {
                prio.setStoragePriority(priority);
            }
        }

        @Override
        public String customName() {
            Component custom = null;
            if (controller instanceof AEBaseBlockEntity aeBe) {
                custom = aeBe.getCustomName();
            }
            if (custom == null && controller instanceof Nameable nameable) {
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
            return controller.getBlockState().getBlock().getName();
        }

        @Override
        public ItemStack blockIcon() {
            return controller.getBlockState().getBlock().asItem().getDefaultInstance();
        }

        @Override
        public boolean isEcoDrive() {
            return true;
        }

        @Override
        public ItemStack getCellStack(int slot) {
            IECOCellWorkbenchDrive drive = driveAt(slot);
            if (drive == null) {
                return ItemStack.EMPTY;
            }
            IECOStorageCell inv = drive.getCellInventory();
            if (inv != null) {
                inv.persist();
            }
            return nonNullStack(drive.getCellStack());
        }

        @Override
        public CellState getCellState(int slot) {
            StorageCell inv = getCellInventory(slot);
            if (inv != null) {
                return inv.getStatus();
            }
            return getCellStack(slot).isEmpty() ? CellState.ABSENT : CellState.NOT_EMPTY;
        }

        @Override
        public @Nullable StorageCell getCellInventory(int slot) {
            IECOCellWorkbenchDrive drive = driveAt(slot);
            return drive != null ? drive.getCellInventory() : null;
        }

        @Override
        public CellStats getCellStats(int slot) {
            IECOCellWorkbenchDrive drive = driveAt(slot);
            if (drive == null) {
                return CellStats.EMPTY;
            }
            IECOStorageCell inv = drive.getCellInventory();
            if (inv != null) {
                long usedBytes = Math.max(0L, inv.getUsedBytes());
                long totalBytes = Math.max(0L, inv.getTotalBytes());
                long usedTypes = Math.max(0L, inv.getStoredItemTypes());
                long totalTypes = inv.hasInfiniteTypeCapacity() ? 0L : Math.max(0L, inv.getTotalItemTypes());
                boolean infiniteFull = totalBytes == 0L
                        && WcwtDriveSession.isInfiniteOrFullState(nonNullStack(drive.getCellStack()), inv.getStatus());
                return new CellStats(usedBytes, totalBytes, usedTypes, totalTypes, infiniteFull);
            }
            ItemStack stack = nonNullStack(drive.getCellStack());
            if (stack.isEmpty()) {
                return CellStats.EMPTY;
            }
            // A drive holding an installed cell without a local cell inventory (e.g. infinite-mode member) renders full.
            boolean lockedInfinite = !drive.canExtractCell()
                    || WcwtDriveSession.isInfiniteOrFullState(stack, getCellState(slot));
            return new CellStats(0, 0, 0, 0, lockedInfinite);
        }

        @Override
        public void clickCell(ServerPlayer player, AbstractContainerMenu menu, int slot, boolean shift) {
            IECOCellWorkbenchDrive drive = driveAt(slot);
            if (drive == null) {
                return;
            }
            IECOStorageCell inv = drive.getCellInventory();
            if (inv != null) {
                inv.persist();
            }
            ItemStack carried = menu.getCarried();
            ItemStack inSlot = nonNullStack(drive.getCellStack());
            boolean canExtract = drive.canExtractCell();
            if (carried.isEmpty()) {
                if (inSlot.isEmpty() || !canExtract) {
                    return;
                }
                ItemStack taken = inSlot.copy();
                // ICellHost.setCellStack expects null to clear the installed cell.
                drive.setCellStack(null);
                if (!nonNullStack(drive.getCellStack()).isEmpty()) {
                    return;
                }
                if (shift) {
                    if (!player.getInventory().add(taken)) {
                        drive.setCellStack(taken);
                    }
                } else {
                    menu.setCarried(taken);
                }
            } else {
                ItemStack single = carried.copyWithCount(1);
                if (!drive.isItemValid(single)) {
                    return;
                }
                if (inSlot.isEmpty()) {
                    drive.setCellStack(single);
                    if (nonNullStack(drive.getCellStack()).isEmpty()) {
                        return;
                    }
                    carried.shrink(1);
                    menu.setCarried(carried.isEmpty() ? ItemStack.EMPTY : carried);
                } else if (carried.getCount() == 1 && canExtract) {
                    ItemStack taken = inSlot.copy();
                    drive.setCellStack(single);
                    ItemStack after = nonNullStack(drive.getCellStack());
                    if (after.isEmpty() || after == inSlot) {
                        return;
                    }
                    menu.setCarried(taken);
                }
            }
        }

        @Override
        public boolean tryInsertCell(ItemStack stack) {
            if (stack.isEmpty()) {
                return false;
            }
            ItemStack single = stack.copyWithCount(1);
            for (int i = 0; i < drives.size(); i++) {
                IECOCellWorkbenchDrive drive = driveAt(i);
                if (drive == null) {
                    continue;
                }
                if (!nonNullStack(drive.getCellStack()).isEmpty()) {
                    continue;
                }
                if (!drive.isItemValid(single)) {
                    continue;
                }
                drive.setCellStack(single);
                if (!nonNullStack(drive.getCellStack()).isEmpty()) {
                    stack.shrink(1);
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean editCell(int slot, CellEdit edit) {
            IECOCellWorkbenchDrive drive = driveAt(slot);
            if (drive == null) {
                return false;
            }
            IECOStorageCell inv = drive.getCellInventory();
            if (inv != null) {
                inv.persist();
            }
            ItemStack current = nonNullStack(drive.getCellStack());
            if (!WcwtDriveSession.isWorkbenchEditable(current)
                    || !(current.getItem() instanceof ICellWorkbenchItem cwi)) {
                return false;
            }
            ItemStack copy = current.copy();
            if (edit.apply(copy, cwi)) {
                drive.setCellStack(copy);
                drive.reloadCellConfiguration();
                return true;
            }
            return false;
        }
    }
}
