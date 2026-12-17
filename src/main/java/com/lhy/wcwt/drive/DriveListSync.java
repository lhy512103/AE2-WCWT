package com.lhy.wcwt.drive;

import com.lhy.wcwt.network.DriveListPacket;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Remembers which drives and cells a player has been sent, so that only the changed ones are sent again. A cell can
 * weigh a kilobyte or more, and on a working network some of them change all the time.
 */
final class DriveListSync {
    private record SentCell(Item item, DataComponentPatch components, DriveHost.CellStats stats, boolean editable) {
    }

    private record SentDrive(String name, String dimension, int priority, Item icon, SentCell[] cells) {
        boolean hasHeader(String name, String dimension, int priority, Item icon, int cellCount) {
            return this.priority == priority && this.icon == icon && this.name.equals(name)
                    && this.dimension.equals(dimension) && cells.length == cellCount;
        }
    }

    private Map<Long, SentDrive> sent = new HashMap<>();
    private boolean complete;

    /** The next packet will contain everything. */
    void reset() {
        sent = new HashMap<>();
        complete = false;
    }

    /** Returns what changed since the last call, or null if nothing did. */
    @Nullable
    DriveListPacket update(List<DriveHost> hosts) {
        var now = new HashMap<Long, SentDrive>();
        var changed = new ArrayList<DriveListPacket.Drive>();
        for (var host : hosts) {
            if (now.size() >= DriveListPacket.MAX_DRIVES) {
                break;
            }
            int slots = Math.min(host.totalSlots(), DriveListPacket.MAX_CELLS_PER_DRIVE);
            if (slots <= 0) {
                continue;
            }
            var drive = update(host, slots, now);
            if (drive != null) {
                changed.add(drive);
            }
        }
        var removed = sent.keySet().stream().filter(pos -> !now.containsKey(pos)).toList();
        sent = now;
        if (complete && changed.isEmpty() && removed.isEmpty()) {
            return null;
        }
        var packet = new DriveListPacket(!complete, removed, changed);
        complete = true;
        return packet;
    }

    @Nullable
    private DriveListPacket.Drive update(DriveHost host, int slots, Map<Long, SentDrive> now) {
        var level = host.level();
        var dimension = level != null ? level.dimension().location().toString() : "";
        var name = host.customName();
        var icon = host.blockIcon();
        int priority = host.priority();

        var before = sent.get(host.pos());
        boolean sameHeader = before != null
                && before.hasHeader(name, dimension, priority, icon.getItem(), slots);
        var sentCells = new SentCell[slots];
        var cells = new ArrayList<DriveListPacket.Cell>(slots);
        boolean sameCells = true;
        for (int slot = 0; slot < slots; slot++) {
            var stack = host.getCellStack(slot);
            var cell = stack.isEmpty() ? null : new SentCell(stack.getItem(), stack.getComponentsPatch(),
                    host.getCellStats(slot), DriveHosts.isWorkbenchEditable(stack));
            sentCells[slot] = cell;
            if (before != null && slot < before.cells.length && Objects.equals(cell, before.cells[slot])) {
                cells.add(DriveListPacket.Cell.UNCHANGED);
            } else {
                sameCells = false;
                cells.add(cell == null ? DriveListPacket.Cell.EMPTY
                        : new DriveListPacket.Cell(stack.copy(), cell.stats, cell.editable, null));
            }
        }
        now.put(host.pos(), new SentDrive(name, dimension, priority, icon.getItem(), sentCells));
        return sameHeader && sameCells ? null
                : new DriveListPacket.Drive(host.pos(), name, dimension, priority, host.isEcoDrive(), icon.copy(),
                        cells);
    }
}
