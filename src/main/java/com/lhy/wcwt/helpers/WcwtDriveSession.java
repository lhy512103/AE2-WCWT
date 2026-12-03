package com.lhy.wcwt.helpers;

import appeng.api.config.FuzzyMode;
import appeng.api.config.IncludeExclude;
import appeng.api.networking.IGrid;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.ICellWorkbenchItem;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEItems;
import appeng.me.cells.BasicCellInventory;
import com.lhy.wcwt.network.DriveActionPacket;
import com.lhy.wcwt.network.DriveCellDetailPacket;
import com.lhy.wcwt.network.DriveListPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

/**
 * Server-side state of one player's drive panel: list/detail sync and in-place cell editing.
 * <p>
 * Performance rules: nothing runs while the panel is closed; the drive list is rebuilt at most every
 * {@link #LIST_INTERVAL_TICKS} ticks and sent only when its signature changes; the cell detail is sent only for
 * the one selected cell and only when it changes. Cell stacks themselves never cross the wire.
 */
public final class WcwtDriveSession {
    private static final int LIST_INTERVAL_TICKS = 10;
    private static final int DETAIL_INTERVAL_TICKS = 4;
    private static final FuzzyMode[] FUZZY_ORDER = {
            FuzzyMode.IGNORE_ALL, FuzzyMode.PERCENT_99, FuzzyMode.PERCENT_75, FuzzyMode.PERCENT_50,
            FuzzyMode.PERCENT_25};

    private boolean open;
    private int listCooldown;
    private int detailCooldown;
    private long lastListSignature = Long.MIN_VALUE;
    private long lastDetailSignature = Long.MIN_VALUE;

    private boolean hasSelection;
    private long selectedPos;
    private int selectedSlot = -1;
    /** AE2 copy mode: KEEP carries the last edited filter onto the next selected cell whose filter is empty. */
    private boolean copyKeep;
    private List<GenericStack> keptConfig = List.of();

    /** Called from the menu's broadcastChanges on the server. */
    public void tick(ServerPlayer player, @Nullable IGrid grid, boolean panelOpen) {
        if (!panelOpen || grid == null) {
            if (open) {
                reset();
            }
            return;
        }
        open = true;
        if (listCooldown-- <= 0) {
            listCooldown = LIST_INTERVAL_TICKS;
            var drives = summarize(collectDrives(grid));
            long signature = listSignature(drives);
            if (signature != lastListSignature) {
                lastListSignature = signature;
                PacketDistributor.sendToPlayer(player, new DriveListPacket(drives));
            }
        }
        if (detailCooldown-- <= 0) {
            detailCooldown = DETAIL_INTERVAL_TICKS;
            syncDetail(player, grid);
        }
    }

    private void reset() {
        open = false;
        listCooldown = 0;
        detailCooldown = 0;
        lastListSignature = Long.MIN_VALUE;
        lastDetailSignature = Long.MIN_VALUE;
        clearSelection();
    }

    private void clearSelection() {
        hasSelection = false;
        selectedSlot = -1;
    }

    /** Forces both packets to be rebuilt on the next tick, e.g. right after the player changed something. */
    private void markDirty() {
        listCooldown = 0;
        detailCooldown = 0;
    }

    public void handle(ServerPlayer player, AbstractContainerMenu menu, @Nullable IGrid grid,
                       DriveActionPacket packet) {
        if (grid == null) {
            return;
        }
        switch (packet.action()) {
            case CELL_CLICK -> {
                var drive = findDrive(grid, packet.pos());
                if (drive != null && validSlot(packet.slot())) {
                    clickCell(player, menu, drive, packet.slot(), packet.value() == 1);
                }
            }
            case PRIORITY -> {
                var drive = findDrive(grid, packet.pos());
                if (drive != null && drive.getPriority() != packet.value()) {
                    drive.setPriority(packet.value());
                }
            }
            case SELECT -> {
                var drive = findDrive(grid, packet.pos());
                if (drive != null && validSlot(packet.slot())
                        && drive.getInternalInventory().getStackInSlot(packet.slot()).getItem()
                        instanceof ICellWorkbenchItem) {
                    rememberKeptConfig(grid);
                    hasSelection = true;
                    selectedPos = packet.pos();
                    selectedSlot = packet.slot();
                    if (copyKeep && !keptConfig.isEmpty()) {
                        editSelected(grid, (stack, cwi) -> {
                            var config = cwi.getConfigInventory(stack);
                            if (config == null || !config.isEmpty()) {
                                return false;
                            }
                            for (int i = 0; i < Math.min(config.size(), keptConfig.size()); i++) {
                                var kept = keptConfig.get(i);
                                config.setStack(i, kept != null && config.isAllowedIn(i, kept.what()) ? kept : null);
                            }
                            return true;
                        });
                    }
                    lastDetailSignature = Long.MIN_VALUE;
                }
            }
            case DESELECT -> {
                rememberKeptConfig(grid);
                clearSelection();
                lastDetailSignature = Long.MIN_VALUE;
            }
            case PARTITION -> editSelected(grid, (stack, cwi) -> {
                var config = cwi.getConfigInventory(stack);
                if (config == null) {
                    return false;
                }
                var cellInv = StorageCells.getCellInventory(stack, null);
                int slot = 0;
                if (cellInv != null) {
                    for (var entry : cellInv.getAvailableStacks()) {
                        if (slot >= config.size()) {
                            break;
                        }
                        config.setStack(slot++, new GenericStack(entry.getKey(), 0));
                    }
                }
                while (slot < config.size()) {
                    config.setStack(slot++, null);
                }
                return true;
            });
            case CLEAR -> editSelected(grid, (stack, cwi) -> {
                var config = cwi.getConfigInventory(stack);
                if (config == null) {
                    return false;
                }
                config.clear();
                return true;
            });
            case COPY_MODE -> {
                copyKeep = !copyKeep;
                if (!copyKeep) {
                    keptConfig = List.of();
                }
                lastDetailSignature = Long.MIN_VALUE;
            }
            case FUZZY -> editSelected(grid, (stack, cwi) -> {
                var current = cwi.getFuzzyMode(stack);
                int index = 0;
                for (int i = 0; i < FUZZY_ORDER.length; i++) {
                    if (FUZZY_ORDER[i] == current) {
                        index = i;
                    }
                }
                int step = packet.value() < 0 ? -1 : 1;
                cwi.setFuzzyMode(stack, FUZZY_ORDER[Math.floorMod(index + step, FUZZY_ORDER.length)]);
                return true;
            });
            case CONFIG_SET -> editSelected(grid, (stack, cwi) -> {
                var config = cwi.getConfigInventory(stack);
                int idx = packet.slot();
                if (config == null || idx < 0 || idx >= config.size()) {
                    return false;
                }
                AEKey key = packet.key();
                if (key == null) {
                    config.setStack(idx, null);
                } else if (config.isAllowedIn(idx, key)) {
                    config.setStack(idx, new GenericStack(key, 0));
                } else {
                    return false;
                }
                return true;
            });
            case UPGRADE_CLICK -> editSelected(grid, (stack, cwi) -> {
                var upgrades = cwi.getUpgrades(stack);
                int idx = packet.slot();
                if (upgrades == null || idx < 0 || idx >= upgrades.size()) {
                    return false;
                }
                var carried = menu.getCarried();
                if (carried.isEmpty()) {
                    var taken = upgrades.extractItem(idx, 1, false);
                    if (taken.isEmpty()) {
                        return false;
                    }
                    menu.setCarried(taken);
                    return true;
                }
                if (!upgrades.getStackInSlot(idx).isEmpty()) {
                    return false;
                }
                var remainder = upgrades.insertItem(idx, carried.copyWithCount(1), false);
                if (!remainder.isEmpty()) {
                    return false;
                }
                carried.shrink(1);
                menu.setCarried(carried.isEmpty() ? ItemStack.EMPTY : carried);
                return true;
            });
        }
        markDirty();
    }

    private void clickCell(ServerPlayer player, AbstractContainerMenu menu, DriveBlockEntity drive, int slot,
                           boolean shift) {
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
        if (hasSelection && selectedPos == drive.getBlockPos().asLong() && selectedSlot == slot) {
            clearSelection();
            lastDetailSignature = Long.MIN_VALUE;
        }
    }

    @FunctionalInterface
    private interface CellEdit {
        /** Edits {@code stack} (a copy of the drive's cell) in place; returns whether to write it back. */
        boolean apply(ItemStack stack, ICellWorkbenchItem cwi);
    }

    /**
     * Edits the selected cell without taking it out of the drive: work on a copy, then write it back with
     * setItemDirect so the drive persists the stored items first and rebuilds its cell handler afterwards.
     */
    private void editSelected(IGrid grid, CellEdit edit) {
        if (!hasSelection) {
            return;
        }
        var drive = findDrive(grid, selectedPos);
        if (drive == null) {
            clearSelection();
            return;
        }
        var inv = drive.getInternalInventory();
        var current = inv.getStackInSlot(selectedSlot);
        if (!(current.getItem() instanceof ICellWorkbenchItem cwi)) {
            clearSelection();
            return;
        }
        var copy = current.copy();
        if (edit.apply(copy, cwi)) {
            inv.setItemDirect(selectedSlot, copy);
        }
    }

    private void rememberKeptConfig(IGrid grid) {
        if (!copyKeep || !hasSelection) {
            return;
        }
        var drive = findDrive(grid, selectedPos);
        if (drive == null) {
            return;
        }
        var stack = drive.getInternalInventory().getStackInSlot(selectedSlot);
        if (stack.getItem() instanceof ICellWorkbenchItem cwi) {
            var config = cwi.getConfigInventory(stack);
            if (config == null) {
                keptConfig = List.of();
                return;
            }
            var kept = new ArrayList<GenericStack>(config.size());
            for (int i = 0; i < config.size(); i++) {
                kept.add(config.getStack(i));
            }
            keptConfig = kept;
        }
    }

    private void syncDetail(ServerPlayer player, IGrid grid) {
        DriveCellDetailPacket packet = hasSelection ? buildDetail(grid) : null;
        if (packet == null) {
            if (hasSelection) {
                clearSelection();
            }
            if (lastDetailSignature != 0L) {
                lastDetailSignature = 0L;
                PacketDistributor.sendToPlayer(player, DriveCellDetailPacket.closed());
            }
            return;
        }
        long signature = detailSignature(packet);
        if (signature == 0L) {
            signature = 1L;
        }
        if (signature != lastDetailSignature) {
            lastDetailSignature = signature;
            PacketDistributor.sendToPlayer(player, packet);
        }
    }

    @Nullable
    private DriveCellDetailPacket buildDetail(IGrid grid) {
        var drive = findDrive(grid, selectedPos);
        if (drive == null) {
            return null;
        }
        var stack = drive.getInternalInventory().getStackInSlot(selectedSlot);
        if (!(stack.getItem() instanceof ICellWorkbenchItem cwi)) {
            return null;
        }
        var config = cwi.getConfigInventory(stack);
        int configSize = config != null ? Math.min(config.size(), DriveCellDetailPacket.MAX_CONFIG) : 0;
        var keys = new ArrayList<AEKey>(configSize);
        for (int i = 0; i < configSize; i++) {
            var s = config.getStack(i);
            keys.add(s != null ? s.what() : null);
        }
        var upgradeInv = cwi.getUpgrades(stack);
        int upgradeSize = upgradeInv != null ? Math.min(upgradeInv.size(), DriveCellDetailPacket.MAX_UPGRADES) : 0;
        var upgrades = new ArrayList<ItemStack>(upgradeSize);
        for (int i = 0; i < upgradeSize; i++) {
            upgrades.add(upgradeInv.getStackInSlot(i).copy());
        }
        long usedBytes = 0, totalBytes = 0, usedTypes = 0, totalTypes = 0;
        if (drive.getOriginalCellInventory(selectedSlot) instanceof BasicCellInventory basic) {
            usedBytes = basic.getUsedBytes();
            totalBytes = basic.getTotalBytes();
            usedTypes = basic.getStoredItemTypes();
            totalTypes = basic.getTotalItemTypes();
        }
        var fuzzyMode = cwi.getFuzzyMode(stack);
        int fuzzyOrdinal = fuzzyMode != null ? fuzzyMode.ordinal() : FuzzyMode.IGNORE_ALL.ordinal();
        boolean fuzzyAvailable = upgradeInv != null && upgradeInv.isInstalled(AEItems.FUZZY_CARD);
        return new DriveCellDetailPacket(selectedPos, selectedSlot, keys, upgrades,
                fuzzyOrdinal, fuzzyAvailable, copyKeep,
                usedBytes, totalBytes, usedTypes, totalTypes);
    }

    private static long detailSignature(DriveCellDetailPacket p) {
        long h = p.pos() * 31 + p.slot();
        for (var key : p.config()) {
            h = h * 31 + Objects.hashCode(key);
        }
        for (var up : p.upgrades()) {
            h = h * 31 + (up.isEmpty() ? 0 : System.identityHashCode(up.getItem()) * 64L + up.getCount());
        }
        h = h * 31 + p.fuzzyMode();
        h = h * 31 + (p.fuzzyAvailable() ? 1 : 0);
        h = h * 31 + (p.copyKeep() ? 1 : 0);
        h = h * 31 + p.usedBytes();
        h = h * 31 + p.totalBytes();
        h = h * 31 + p.usedTypes();
        h = h * 31 + p.totalTypes();
        return h;
    }

    private static boolean validSlot(int slot) {
        return slot >= 0 && slot < DriveListPacket.CELLS_PER_DRIVE;
    }

    /** Only drives on the terminal's own grid are reachable; a client cannot address an arbitrary position. */
    @Nullable
    private static DriveBlockEntity findDrive(IGrid grid, long pos) {
        for (var drive : grid.getMachines(DriveBlockEntity.class)) {
            if (!drive.isRemoved() && drive.getBlockPos().asLong() == pos) {
                return drive;
            }
        }
        for (var machineClass : grid.getMachineClasses()) {
            if (!DriveBlockEntity.class.isAssignableFrom(machineClass)
                    || machineClass == DriveBlockEntity.class) {
                continue;
            }
            for (var node : grid.getMachineNodes(machineClass)) {
                if (node.getOwner() instanceof DriveBlockEntity drive && !drive.isRemoved()
                        && drive.getBlockPos().asLong() == pos) {
                    return drive;
                }
            }
        }
        return null;
    }

    private static List<DriveBlockEntity> collectDrives(IGrid grid) {
        var drives = new ArrayList<DriveBlockEntity>();
        var seenPositions = new HashSet<Long>();
        for (var drive : grid.getMachines(DriveBlockEntity.class)) {
            if (!drive.isRemoved() && seenPositions.add(drive.getBlockPos().asLong())) {
                drives.add(drive);
            }
        }
        // Grid.getMachines uses an exact owner-class index. Include compatible drive subclasses too, which AE2
        // stores under their concrete owner class and therefore omits from getMachines(DriveBlockEntity.class).
        for (var machineClass : grid.getMachineClasses()) {
            if (!DriveBlockEntity.class.isAssignableFrom(machineClass)
                    || machineClass == DriveBlockEntity.class) {
                continue;
            }
            for (var node : grid.getMachineNodes(machineClass)) {
                if (node.getOwner() instanceof DriveBlockEntity drive && !drive.isRemoved()
                        && seenPositions.add(drive.getBlockPos().asLong())) {
                    drives.add(drive);
                }
            }
        }
        drives.sort(Comparator.comparingInt(DriveBlockEntity::getPriority).reversed()
                .thenComparingLong(d -> d.getBlockPos().asLong()));
        if (drives.size() > DriveListPacket.MAX_DRIVES) {
            return drives.subList(0, DriveListPacket.MAX_DRIVES);
        }
        return drives;
    }

    private static List<DriveListPacket.Drive> summarize(List<DriveBlockEntity> drives) {
        var result = new ArrayList<DriveListPacket.Drive>(drives.size());
        for (var drive : drives) {
            var cells = new ArrayList<DriveListPacket.Cell>(DriveListPacket.CELLS_PER_DRIVE);
            int count = Math.min(drive.getCellCount(), DriveListPacket.CELLS_PER_DRIVE);
            for (int slot = 0; slot < DriveListPacket.CELLS_PER_DRIVE; slot++) {
                var item = slot < count ? drive.getCellItem(slot) : null;
                if (item == null) {
                    cells.add(DriveListPacket.Cell.EMPTY);
                    continue;
                }
                long usedBytes = 0, totalBytes = 0, usedTypes = 0, totalTypes = 0;
                List<ItemStack> upgrades = List.of();
                List<GenericStack> contentPreview = List.of();
                boolean hasMoreContent = false;
                boolean preformatted = false;
                boolean whitelist = true;
                boolean fuzzy = false;
                if (drive.getOriginalCellInventory(slot) instanceof BasicCellInventory basic) {
                    usedBytes = basic.getUsedBytes();
                    totalBytes = basic.getTotalBytes();
                    usedTypes = basic.getStoredItemTypes();
                    totalTypes = basic.getTotalItemTypes();
                    preformatted = basic.isPreformatted();
                    whitelist = basic.getPartitionListMode() == IncludeExclude.WHITELIST;
                    fuzzy = basic.isFuzzy();
                    var upList = new ArrayList<ItemStack>();
                    for (var up : basic.getUpgradesInventory()) {
                        if (!up.isEmpty()) {
                            upList.add(up.copyWithCount(1));
                        }
                    }
                    upgrades = upList;
                    var available = basic.getAvailableStacks();
                    var preview = new ArrayList<GenericStack>();
                    for (var entry : available) {
                        preview.add(new GenericStack(entry.getKey(), entry.getLongValue()));
                    }
                    int maxShown = 5;
                    if (preview.size() < maxShown && whitelist) {
                        var cfg = basic.getConfigInventory();
                        if (cfg != null) {
                            for (int ci = 0; ci < cfg.size() && preview.size() <= maxShown; ci++) {
                                var what = cfg.getKey(ci);
                                if (what != null && available.get(what) <= 0) {
                                    preview.add(new GenericStack(what, 0));
                                }
                            }
                        }
                    }
                    preview.sort(Comparator.comparingLong(GenericStack::amount).reversed());
                    hasMoreContent = preview.size() > maxShown;
                    if (hasMoreContent) {
                        preview = new ArrayList<>(preview.subList(0, maxShown));
                    }
                    contentPreview = preview;
                }
                cells.add(new DriveListPacket.Cell(item, drive.getCellStatus(slot).ordinal(), usedBytes, totalBytes,
                        usedTypes, totalTypes, upgrades, contentPreview, hasMoreContent, preformatted, whitelist, fuzzy));
            }
            var customName = drive.getCustomName();
            String name = customName != null ? customName.getString() : "";
            result.add(new DriveListPacket.Drive(drive.getBlockPos().asLong(), name, drive.getPriority(), cells));
        }
        return result;
    }

    private static long listSignature(List<DriveListPacket.Drive> drives) {
        long h = drives.size();
        for (var drive : drives) {
            h = h * 31 + drive.pos();
            h = h * 31 + drive.name().hashCode();
            h = h * 31 + drive.priority();
            for (var cell : drive.cells()) {
                h = h * 31 + (cell.item() == null ? 0 : System.identityHashCode(cell.item()));
                h = h * 31 + cell.state();
                h = h * 31 + cell.usedBytes();
                h = h * 31 + cell.usedTypes();
                h = h * 31 + cell.totalBytes();
                h = h * 31 + cell.upgrades().size();
                h = h * 31 + (cell.preformatted() ? 1 : 0) + (cell.whitelist() ? 2 : 0) + (cell.fuzzy() ? 4 : 0);
                for (var preview : cell.contentPreview()) {
                    h = h * 31 + Objects.hashCode(preview.what());
                    h = h * 31 + preview.amount();
                }
            }
        }
        return h;
    }
}
