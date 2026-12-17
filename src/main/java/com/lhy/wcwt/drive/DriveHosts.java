package com.lhy.wcwt.drive;

import appeng.api.networking.IGrid;
import appeng.api.storage.cells.CellState;
import appeng.api.storage.cells.ICellWorkbenchItem;
import appeng.blockentity.storage.DriveBlockEntity;
import com.lhy.wcwt.compat.neoeco.NeoEcoDriveCompat;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

/** Finds the drives of a grid: ME Drives, everything derived from them, and optionally Neo ECO AE storage systems. */
public final class DriveHosts {
    private DriveHosts() {
    }

    /** All drives of the grid, highest priority first. */
    static List<DriveHost> collect(IGrid grid) {
        var hosts = new ArrayList<DriveHost>();
        var seenPositions = new HashSet<Long>();
        for (var machineClass : grid.getMachineClasses()) {
            if (DriveBlockEntity.class.isAssignableFrom(machineClass)) {
                for (var node : grid.getMachineNodes(machineClass)) {
                    if (node.getOwner() instanceof DriveBlockEntity drive && !drive.isRemoved()
                            && seenPositions.add(drive.getBlockPos().asLong())) {
                        hosts.add(new Ae2DriveHost(drive));
                    }
                }
            }
        }
        NeoEcoDriveCompat.collectHosts(grid, hosts, seenPositions);
        hosts.sort(Comparator.comparingInt(DriveHost::priority).reversed().thenComparingLong(DriveHost::pos));
        return hosts;
    }

    @Nullable
    static DriveHost find(IGrid grid, long pos) {
        for (var machineClass : grid.getMachineClasses()) {
            if (DriveBlockEntity.class.isAssignableFrom(machineClass)) {
                for (var node : grid.getMachineNodes(machineClass)) {
                    if (node.getOwner() instanceof DriveBlockEntity drive && !drive.isRemoved()
                            && drive.getBlockPos().asLong() == pos) {
                        return new Ae2DriveHost(drive);
                    }
                }
            }
        }
        return NeoEcoDriveCompat.findHost(grid, pos);
    }

    public static boolean isWorkbenchEditable(ItemStack stack) {
        return !stack.isEmpty()
                && stack.getItem() instanceof ICellWorkbenchItem cell
                && cell.isEditable(stack);
    }

    /** Whether the usage bars of a cell that does not report its size are shown as full. */
    public static boolean isInfiniteOrFullState(ItemStack stack, CellState state) {
        if (state == CellState.FULL || state == CellState.TYPES_FULL) {
            return true;
        }
        if (stack.isEmpty()) {
            return false;
        }
        var path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        return path.contains("infinity") || path.contains("infinite") || path.contains("creative")
                || state == CellState.NOT_EMPTY;
    }
}
