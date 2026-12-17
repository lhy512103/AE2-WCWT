package com.lhy.wcwt.drive;

import appeng.api.config.FuzzyMode;
import appeng.api.networking.IGrid;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.ICellWorkbenchItem;
import appeng.core.definitions.AEItems;
import com.lhy.wcwt.compat.WcwtMegaCellsCompat;
import com.lhy.wcwt.network.DriveActionPacket;
import com.lhy.wcwt.network.DriveCellDetailPacket;
import com.lhy.wcwt.network.DriveImportBookmarksPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;

/**
 * Server-side state of one player's drive panel: list/detail sync, in-place cell editing,
 * clickable chat coordinates and quick insertion of cells.
 */
public final class DriveSession {
    private static final int LIST_INTERVAL_TICKS = 10;
    private static final int DETAIL_INTERVAL_TICKS = 4;
    private static final FuzzyMode[] FUZZY_ORDER = {
            FuzzyMode.IGNORE_ALL, FuzzyMode.PERCENT_99, FuzzyMode.PERCENT_75, FuzzyMode.PERCENT_50,
            FuzzyMode.PERCENT_25};

    private final DriveListSync list = new DriveListSync();
    private boolean open;
    private int listCooldown;
    private int detailCooldown;
    private long lastDetailSignature = Long.MIN_VALUE;

    private boolean hasSelection;
    private long selectedPos;
    private int selectedSlot = -1;
    /** AE2 copy mode: KEEP carries the last edited filter onto the next selected cell whose filter is empty. */
    private boolean copyKeep;
    private List<GenericStack> keptConfig = List.of();
    @Nullable
    private List<Long> visibleDriveOrder;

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
            syncList(player, grid);
        }
        if (detailCooldown-- <= 0) {
            detailCooldown = DETAIL_INTERVAL_TICKS;
            syncDetail(player, grid);
        }
    }

    private void syncList(ServerPlayer player, IGrid grid) {
        var packet = list.update(DriveHosts.collect(grid));
        if (packet != null) {
            PacketDistributor.sendToPlayer(player, packet);
        }
    }

    private void reset() {
        open = false;
        list.reset();
        listCooldown = 0;
        detailCooldown = 0;
        lastDetailSignature = Long.MIN_VALUE;
        visibleDriveOrder = null;
        clearSelection();
    }

    public void setVisibleDriveOrder(List<Long> positions) {
        this.visibleDriveOrder = List.copyOf(positions);
    }

    public boolean tryQuickInsertCell(@Nullable IGrid grid, ItemStack stack) {
        if (grid == null || stack.isEmpty()) {
            return false;
        }
        for (var host : quickInsertOrder(DriveHosts.collect(grid))) {
            if (host.tryInsertCell(stack)) {
                markDirty();
                return true;
            }
        }
        return false;
    }

    /** Only the drives the player sees, in the order they are shown, once the client has sent it. */
    private List<DriveHost> quickInsertOrder(List<DriveHost> hosts) {
        if (visibleDriveOrder == null) {
            return hosts;
        }
        var byPosition = new HashMap<Long, DriveHost>();
        for (var host : hosts) {
            byPosition.put(host.pos(), host);
        }
        return visibleDriveOrder.stream().map(byPosition::get).filter(Objects::nonNull).toList();
    }

    private void clearSelection() {
        hasSelection = false;
        selectedSlot = -1;
    }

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
                var host = DriveHosts.find(grid, packet.pos());
                if (host != null && validSlot(host, packet.slot())) {
                    host.clickCell(player, menu, packet.slot(), packet.value() == 1);
                    if (hasSelection && selectedPos == host.pos() && selectedSlot == packet.slot()) {
                        clearSelection();
                        lastDetailSignature = Long.MIN_VALUE;
                    }
                }
            }
            case PRIORITY -> {
                var host = DriveHosts.find(grid, packet.pos());
                if (host != null && host.priority() != packet.value()) {
                    host.setPriority(packet.value());
                    syncList(player, grid);
                }
            }
            case CHAT_COORDS -> {
                var host = DriveHosts.find(grid, packet.pos());
                if (host != null) {
                    sendDriveCoordinatesToChat(player, host);
                }
                return;
            }
            case SELECT -> {
                var host = DriveHosts.find(grid, packet.pos());
                if (host != null && validSlot(host, packet.slot())
                        && DriveHosts.isWorkbenchEditable(host.getCellStack(packet.slot()))) {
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
                var host = DriveHosts.find(grid, selectedPos);
                var cellInv = host != null ? host.getCellInventory(selectedSlot) : null;
                if (cellInv == null) {
                    cellInv = StorageCells.getCellInventory(stack, null);
                }
                int slot = 0;
                if (cellInv != null) {
                    for (var entry : cellInv.getAvailableStacks()) {
                        if (slot >= config.size()) {
                            break;
                        }
                        if (config.isAllowedIn(slot, entry.getKey())) {
                            config.setStack(slot++, new GenericStack(entry.getKey(), 0));
                        }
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
            case COMPRESSION_CUTOFF -> editSelected(grid, (stack, cwi) ->
                    WcwtMegaCellsCompat.switchCompressionCutoff(stack, packet.value() >= 0));
        }
        markDirty();
    }

    public void importBookmarks(ServerPlayer player, @Nullable IGrid grid, DriveImportBookmarksPacket packet) {
        if (grid == null || !hasSelection || packet.keys().isEmpty()) {
            return;
        }
        editSelected(grid, (stack, cwi) -> {
            var config = cwi.getConfigInventory(stack);
            if (config == null || config.size() <= 0) {
                return false;
            }
            var seen = new LinkedHashSet<AEKey>();
            for (int i = 0; i < config.size(); i++) {
                var existing = config.getKey(i);
                if (existing != null) {
                    seen.add(existing);
                }
            }
            boolean changed = false;
            int writeIndex = 0;
            for (var key : packet.keys()) {
                if (key == null || seen.contains(key)) {
                    continue;
                }
                while (writeIndex < config.size() && config.getStack(writeIndex) != null) {
                    writeIndex++;
                }
                if (writeIndex >= config.size()) {
                    break;
                }
                if (config.isAllowedIn(writeIndex, key)) {
                    config.setStack(writeIndex, new GenericStack(key, 0));
                    seen.add(key);
                    writeIndex++;
                    changed = true;
                }
            }
            return changed;
        });
        markDirty();
    }

    private static void sendDriveCoordinatesToChat(ServerPlayer player, DriveHost host) {
        BlockPos bp = host.blockPos();
        Level level = host.level();
        String dimId = level != null ? level.dimension().location().toString() : "minecraft:overworld";
        String coordsText = bp.getX() + ", " + bp.getY() + ", " + bp.getZ();
        boolean canTeleport = player.hasPermissions(2);

        var coordsComponent = Component.literal("[" + coordsText + "]").withStyle(style -> {
            var styled = style.withColor(ChatFormatting.AQUA).withUnderlined(canTeleport);
            if (canTeleport) {
                String cmd = "/execute in " + dimId + " run tp @s " + bp.getX() + " " + (bp.getY() + 1) + " " + bp.getZ();
                styled = styled
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, cmd))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                Component.translatable("gui.wcwt.drive.tp_hover", dimId)));
            } else {
                styled = styled
                        .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, coordsText))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                Component.translatable("gui.wcwt.drive.copy_coords_hover")));
            }
            return styled;
        });

        var msg = Component.empty()
                .append(host.displayName().copy().withStyle(ChatFormatting.WHITE))
                .append(Component.literal(" "))
                .append(coordsComponent)
                .append(Component.literal(" (" + dimId + ")").withStyle(ChatFormatting.GRAY));
        player.sendSystemMessage(msg);
    }

    private void editSelected(IGrid grid, DriveHost.CellEdit edit) {
        if (!hasSelection) {
            return;
        }
        var host = DriveHosts.find(grid, selectedPos);
        if (host == null || !validSlot(host, selectedSlot)) {
            clearSelection();
            return;
        }
        if (!DriveHosts.isWorkbenchEditable(host.getCellStack(selectedSlot))) {
            clearSelection();
            return;
        }
        host.editCell(selectedSlot, edit);
    }

    private void rememberKeptConfig(IGrid grid) {
        if (!copyKeep || !hasSelection) {
            return;
        }
        var host = DriveHosts.find(grid, selectedPos);
        if (host == null || !validSlot(host, selectedSlot)) {
            return;
        }
        var stack = host.getCellStack(selectedSlot);
        if (DriveHosts.isWorkbenchEditable(stack) && stack.getItem() instanceof ICellWorkbenchItem cwi) {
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
        var host = DriveHosts.find(grid, selectedPos);
        if (host == null || !validSlot(host, selectedSlot)) {
            return null;
        }
        var stack = host.getCellStack(selectedSlot);
        if (!DriveHosts.isWorkbenchEditable(stack) || !(stack.getItem() instanceof ICellWorkbenchItem cwi)) {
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
        var stats = host.getCellStats(selectedSlot);
        var fuzzyMode = cwi.getFuzzyMode(stack);
        int fuzzyOrdinal = fuzzyMode != null ? fuzzyMode.ordinal() : FuzzyMode.IGNORE_ALL.ordinal();
        boolean fuzzyAvailable = upgradeInv != null && upgradeInv.isInstalled(AEItems.FUZZY_CARD);
        ItemStack cutoffItem = WcwtMegaCellsCompat.getCompressionCutoffItem(stack);
        return new DriveCellDetailPacket(selectedPos, selectedSlot, stack.copy(), keys, upgrades,
                fuzzyOrdinal, fuzzyAvailable, copyKeep,
                stats.usedBytes(), stats.totalBytes(), stats.usedTypes(), stats.totalTypes(),
                stats.infiniteFull(), cutoffItem);
    }

    private static long detailSignature(DriveCellDetailPacket p) {
        long h = p.pos() * 31 + p.slot();
        h = h * 31 + ItemStack.hashItemAndComponents(p.cellStack());
        for (var key : p.config()) {
            h = h * 31 + Objects.hashCode(key);
        }
        for (var up : p.upgrades()) {
            h = h * 31 + (up.isEmpty() ? 0 : ItemStack.hashItemAndComponents(up));
        }
        h = h * 31 + p.fuzzyMode();
        h = h * 31 + (p.fuzzyAvailable() ? 1 : 0);
        h = h * 31 + (p.copyKeep() ? 1 : 0);
        h = h * 31 + p.usedBytes();
        h = h * 31 + p.totalBytes();
        h = h * 31 + p.usedTypes();
        h = h * 31 + p.totalTypes();
        h = h * 31 + (p.infiniteFull() ? 1 : 0);
        h = h * 31 + (p.compressionCutoffItem().isEmpty() ? 0 : ItemStack.hashItemAndComponents(p.compressionCutoffItem()));
        return h;
    }

    private static boolean validSlot(DriveHost host, int slot) {
        return slot >= 0 && slot < host.totalSlots();
    }
}
