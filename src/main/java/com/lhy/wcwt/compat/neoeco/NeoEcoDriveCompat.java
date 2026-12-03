package com.lhy.wcwt.compat.neoeco;

import appeng.api.networking.IGrid;
import appeng.api.storage.cells.CellState;
import appeng.api.storage.cells.ICellWorkbenchItem;
import appeng.api.storage.cells.StorageCell;
import appeng.blockentity.AEBaseBlockEntity;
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

import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;

/**
 * Optional compatibility bridge for Neo ECO AE storage subsystems in the WCWT drive panel.
 * Uses cached reflection against {@code ECOStorageSystemBlockEntity} / {@code ECODriveBlockEntity} so the mod
 * stays completely decoupled from Neo ECO AE and its transitive libraries (such as LowDragLib2) at compile and
 * runtime.
 */
public final class NeoEcoDriveCompat {
    private static final String MOD_ID = "neoecoae";

    private static volatile boolean initialized;
    private static @Nullable Handles handles;

    private NeoEcoDriveCompat() {
    }

    public static boolean isLoaded() {
        return ModList.get().isLoaded(MOD_ID);
    }

    @Nullable
    private static Handles resolveHandles() {
        if (!isLoaded()) {
            return null;
        }
        if (!initialized) {
            synchronized (NeoEcoDriveCompat.class) {
                if (!initialized) {
                    handles = loadHandles();
                    initialized = true;
                }
            }
        }
        return handles;
    }

    @Nullable
    private static Handles loadHandles() {
        try {
            Class<?> controllerClass = Class.forName(
                    "cn.dancingsnow.neoecoae.blocks.entity.storage.ECOStorageSystemBlockEntity");
            Class<?> driveClass = Class.forName(
                    "cn.dancingsnow.neoecoae.blocks.entity.storage.ECODriveBlockEntity");
            Class<?> ecoCellClass = Class.forName(
                    "cn.dancingsnow.neoecoae.api.storage.IECOStorageCell");
            return new Handles(
                    controllerClass,
                    controllerClass.getMethod("isFormed"),
                    controllerClass.getMethod("getStorageUiDrives"),
                    controllerClass.getMethod("getStoragePriority"),
                    controllerClass.getMethod("setStoragePriority", int.class),
                    controllerClass.getMethod("notifyStorageConfigurationChanged"),
                    driveClass,
                    driveClass.getMethod("flushPendingCellWrites"),
                    driveClass.getMethod("getInstalledCellStack"),
                    driveClass.getMethod("setCellStack", ItemStack.class),
                    driveClass.getMethod("isItemValid", ItemStack.class),
                    driveClass.getMethod("canExtractCell"),
                    driveClass.getMethod("getCellInventory"),
                    driveClass.getMethod("isInfiniteMember"),
                    driveClass.getMethod("onCellConfigurationChanged"),
                    driveClass.getMethod("reloadCellConfiguration"),
                    ecoCellClass,
                    ecoCellClass.getMethod("getUsedBytes"),
                    ecoCellClass.getMethod("getTotalBytes"),
                    ecoCellClass.getMethod("getStoredItemTypes"),
                    ecoCellClass.getMethod("getTotalItemTypes"),
                    ecoCellClass.getMethod("hasInfiniteTypeCapacity"));
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static void collectHosts(IGrid grid, List<WcwtDriveHost> out, Set<Long> seenPositions) {
        Handles h = resolveHandles();
        if (h == null) {
            return;
        }
        for (var machineClass : grid.getMachineClasses()) {
            if (!h.controllerClass.isAssignableFrom(machineClass)) {
                continue;
            }
            for (var node : grid.getMachineNodes(machineClass)) {
                Object owner = node.getOwner();
                if (owner instanceof BlockEntity be && h.controllerClass.isInstance(owner)
                        && isEligible(h, be) && seenPositions.add(be.getBlockPos().asLong())) {
                    out.add(new EcoStorageHost(h, be));
                }
            }
        }
    }

    @Nullable
    public static WcwtDriveHost findHost(IGrid grid, long pos) {
        Handles h = resolveHandles();
        if (h == null) {
            return null;
        }
        for (var machineClass : grid.getMachineClasses()) {
            if (!h.controllerClass.isAssignableFrom(machineClass)) {
                continue;
            }
            for (var node : grid.getMachineNodes(machineClass)) {
                Object owner = node.getOwner();
                if (owner instanceof BlockEntity be && h.controllerClass.isInstance(owner)
                        && be.getBlockPos().asLong() == pos && isEligible(h, be)) {
                    return new EcoStorageHost(h, be);
                }
            }
        }
        return null;
    }

    private static boolean isEligible(Handles h, BlockEntity controller) {
        if (controller.isRemoved()) {
            return false;
        }
        try {
            if (!Boolean.TRUE.equals(h.isFormed.invoke(controller))) {
                return false;
            }
            Object list = h.getStorageUiDrives.invoke(controller);
            return list instanceof List<?> drives && !drives.isEmpty();
        } catch (Throwable ignored) {
            return false;
        }
    }

    private record Handles(
            Class<?> controllerClass,
            Method isFormed,
            Method getStorageUiDrives,
            Method getStoragePriority,
            Method setStoragePriority,
            Method notifyStorageConfigurationChanged,
            Class<?> driveClass,
            Method flushPendingCellWrites,
            Method getInstalledCellStack,
            Method setCellStack,
            Method isItemValid,
            Method canExtractCell,
            Method getCellInventory,
            Method isInfiniteMember,
            Method onCellConfigurationChanged,
            Method reloadCellConfiguration,
            Class<?> ecoCellClass,
            Method getUsedBytes,
            Method getTotalBytes,
            Method getStoredItemTypes,
            Method getTotalItemTypes,
            Method hasInfiniteTypeCapacity) {
    }

    private static final class EcoStorageHost implements WcwtDriveHost {
        private final Handles h;
        private final BlockEntity controller;
        private final List<?> drives;

        private EcoStorageHost(Handles h, BlockEntity controller) {
            this.h = h;
            this.controller = controller;
            List<?> resolved = List.of();
            try {
                if (h.getStorageUiDrives.invoke(controller) instanceof List<?> list) {
                    resolved = list;
                }
            } catch (Throwable ignored) {
            }
            this.drives = resolved;
        }

        @Nullable
        private BlockEntity driveAt(int slot) {
            if (slot < 0 || slot >= drives.size()) {
                return null;
            }
            Object raw = drives.get(slot);
            if (raw instanceof BlockEntity be && h.driveClass.isInstance(raw) && !be.isRemoved()) {
                return be;
            }
            return null;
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
            try {
                Object value = h.getStoragePriority.invoke(controller);
                return value instanceof Integer i ? i : 0;
            } catch (Throwable ignored) {
                return 0;
            }
        }

        @Override
        public void setPriority(int priority) {
            try {
                h.setStoragePriority.invoke(controller, priority);
            } catch (Throwable ignored) {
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
            BlockEntity drive = driveAt(slot);
            if (drive == null) {
                return ItemStack.EMPTY;
            }
            try {
                h.flushPendingCellWrites.invoke(drive);
                Object stack = h.getInstalledCellStack.invoke(drive);
                return stack instanceof ItemStack is ? is : ItemStack.EMPTY;
            } catch (Throwable ignored) {
                return ItemStack.EMPTY;
            }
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
            BlockEntity drive = driveAt(slot);
            if (drive == null) {
                return null;
            }
            try {
                Object inv = h.getCellInventory.invoke(drive);
                return inv instanceof StorageCell cell ? cell : null;
            } catch (Throwable ignored) {
                return null;
            }
        }

        @Override
        public CellStats getCellStats(int slot) {
            BlockEntity drive = driveAt(slot);
            if (drive == null) {
                return CellStats.EMPTY;
            }
            boolean infiniteMember = false;
            try {
                infiniteMember = Boolean.TRUE.equals(h.isInfiniteMember.invoke(drive));
            } catch (Throwable ignored) {
            }
            StorageCell inv = getCellInventory(slot);
            if (inv != null && h.ecoCellClass.isInstance(inv)) {
                try {
                    long usedBytes = Math.max(0L, ((Number) h.getUsedBytes.invoke(inv)).longValue());
                    long totalBytes = Math.max(0L, ((Number) h.getTotalBytes.invoke(inv)).longValue());
                    long usedTypes = Math.max(0L, ((Number) h.getStoredItemTypes.invoke(inv)).longValue());
                    boolean infTypes = Boolean.TRUE.equals(h.hasInfiniteTypeCapacity.invoke(inv));
                    long totalTypes = infTypes ? 0L : Math.max(0L, ((Number) h.getTotalItemTypes.invoke(inv)).longValue());
                    boolean infiniteFull = infiniteMember
                            || (totalBytes == 0L && WcwtDriveSession.isInfiniteOrFullState(getCellStack(slot), inv.getStatus()));
                    return new CellStats(usedBytes, totalBytes, usedTypes, totalTypes, infiniteFull);
                } catch (Throwable ignored) {
                }
            }
            ItemStack stack = getCellStack(slot);
            if (stack.isEmpty()) {
                return CellStats.EMPTY;
            }
            return new CellStats(0, 0, 0, 0,
                    infiniteMember || WcwtDriveSession.isInfiniteOrFullState(stack, getCellState(slot)));
        }

        @Override
        public void clickCell(ServerPlayer player, AbstractContainerMenu menu, int slot, boolean shift) {
            BlockEntity drive = driveAt(slot);
            if (drive == null) {
                return;
            }
            try {
                ItemStack carried = menu.getCarried();
                h.flushPendingCellWrites.invoke(drive);
                Object raw = h.getInstalledCellStack.invoke(drive);
                ItemStack inSlot = raw instanceof ItemStack is ? is : ItemStack.EMPTY;
                boolean canExtract = Boolean.TRUE.equals(h.canExtractCell.invoke(drive));
                if (carried.isEmpty()) {
                    if (inSlot.isEmpty() || !canExtract) {
                        return;
                    }
                    ItemStack taken = inSlot.copy();
                    // ECODriveBlockEntity.setCellStack treats null as clear; passing ItemStack.EMPTY fails isItemValid!
                    h.setCellStack.invoke(drive, (Object) null);
                    Object afterRaw = h.getInstalledCellStack.invoke(drive);
                    ItemStack after = afterRaw instanceof ItemStack is ? is : ItemStack.EMPTY;
                    if (!after.isEmpty()) {
                        return;
                    }
                    if (shift) {
                        if (!player.getInventory().add(taken)) {
                            h.setCellStack.invoke(drive, taken);
                        }
                    } else {
                        menu.setCarried(taken);
                    }
                } else {
                    ItemStack single = carried.copyWithCount(1);
                    if (!Boolean.TRUE.equals(h.isItemValid.invoke(drive, single))) {
                        return;
                    }
                    if (inSlot.isEmpty()) {
                        h.setCellStack.invoke(drive, single);
                        Object afterRaw = h.getInstalledCellStack.invoke(drive);
                        ItemStack after = afterRaw instanceof ItemStack is ? is : ItemStack.EMPTY;
                        if (after.isEmpty()) {
                            return;
                        }
                        carried.shrink(1);
                        menu.setCarried(carried.isEmpty() ? ItemStack.EMPTY : carried);
                    } else if (carried.getCount() == 1 && canExtract) {
                        ItemStack taken = inSlot.copy();
                        h.setCellStack.invoke(drive, single);
                        Object afterRaw = h.getInstalledCellStack.invoke(drive);
                        ItemStack after = afterRaw instanceof ItemStack is ? is : ItemStack.EMPTY;
                        if (after.isEmpty() || after == inSlot) {
                            return;
                        }
                        menu.setCarried(taken);
                    }
                }
            } catch (Throwable ignored) {
            }
        }

        @Override
        public boolean tryInsertCell(ItemStack stack) {
            if (stack.isEmpty()) {
                return false;
            }
            ItemStack single = stack.copyWithCount(1);
            for (int i = 0; i < drives.size(); i++) {
                BlockEntity drive = driveAt(i);
                if (drive == null) {
                    continue;
                }
                try {
                    Object raw = h.getInstalledCellStack.invoke(drive);
                    ItemStack existing = raw instanceof ItemStack is ? is : ItemStack.EMPTY;
                    if (!existing.isEmpty()) {
                        continue;
                    }
                    if (!Boolean.TRUE.equals(h.isItemValid.invoke(drive, single))) {
                        continue;
                    }
                    h.setCellStack.invoke(drive, single);
                    Object afterRaw = h.getInstalledCellStack.invoke(drive);
                    ItemStack after = afterRaw instanceof ItemStack is ? is : ItemStack.EMPTY;
                    if (!after.isEmpty()) {
                        stack.shrink(1);
                        return true;
                    }
                } catch (Throwable ignored) {
                }
            }
            return false;
        }

        @Override
        public boolean editCell(int slot, CellEdit edit) {
            BlockEntity drive = driveAt(slot);
            if (drive == null) {
                return false;
            }
            try {
                h.flushPendingCellWrites.invoke(drive);
                Object raw = h.getInstalledCellStack.invoke(drive);
                ItemStack current = raw instanceof ItemStack is ? is : ItemStack.EMPTY;
                if (!WcwtDriveSession.isWorkbenchEditable(current)
                        || !(current.getItem() instanceof ICellWorkbenchItem cwi)) {
                    return false;
                }
                ItemStack copy = current.copy();
                if (edit.apply(copy, cwi)) {
                    h.setCellStack.invoke(drive, copy);
                    h.onCellConfigurationChanged.invoke(drive);
                    h.reloadCellConfiguration.invoke(drive);
                    h.notifyStorageConfigurationChanged.invoke(controller);
                    return true;
                }
            } catch (Throwable ignored) {
            }
            return false;
        }
    }
}
