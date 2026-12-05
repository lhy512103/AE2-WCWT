package com.lhy.wcwt.helpers;

import appeng.api.config.FuzzyMode;
import appeng.api.config.IncludeExclude;
import appeng.api.networking.IGrid;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.CellState;
import appeng.api.storage.cells.ICellWorkbenchItem;
import appeng.api.storage.cells.StorageCell;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.me.cells.BasicCellInventory;
import com.lhy.wcwt.compat.WcwtMegaCellsCompat;
import com.lhy.wcwt.compat.neoeco.NeoEcoDriveCompat;
import com.lhy.wcwt.network.DriveActionPacket;
import com.lhy.wcwt.network.DriveCellDetailPacket;
import com.lhy.wcwt.network.DriveImportBookmarksPacket;
import com.lhy.wcwt.network.DriveListPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Nameable;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Server-side state of one player's drive panel: list/detail sync, in-place cell editing,
 * Quartz Cutting Knife rename support, clickable chat coordinates, and optional Neo ECO AE storage subsystems.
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
            var drives = summarize(collectHosts(grid));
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
        if (visibleDriveOrder != null) {
            for (long pos : visibleDriveOrder) {
                var host = findHost(grid, pos);
                if (host != null && host.tryInsertCell(stack)) {
                    markDirty();
                    return true;
                }
            }
            return false;
        }
        for (var host : collectHosts(grid)) {
            if (host.tryInsertCell(stack)) {
                markDirty();
                return true;
            }
        }
        return false;
    }

    private void clearSelection() {
        hasSelection = false;
        selectedSlot = -1;
    }

    private void markDirty() {
        listCooldown = 0;
        detailCooldown = 0;
    }

    public static boolean isWorkbenchEditable(ItemStack stack) {
        return !stack.isEmpty()
                && stack.getItem() instanceof ICellWorkbenchItem cwi
                && cwi.isEditable(stack);
    }

    public static boolean isInfiniteOrFullState(ItemStack stack, CellState state) {
        if (state == CellState.FULL || state == CellState.TYPES_FULL) {
            return true;
        }
        if (stack.isEmpty()) {
            return false;
        }
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String path = id.getPath().toLowerCase(Locale.ROOT);
        if (path.contains("infinity") || path.contains("infinite") || path.contains("creative")) {
            return true;
        }
        return state == CellState.NOT_EMPTY;
    }

    public void handle(ServerPlayer player, AbstractContainerMenu menu, @Nullable IGrid grid,
                       DriveActionPacket packet) {
        if (grid == null) {
            return;
        }
        switch (packet.action()) {
            case CELL_CLICK -> {
                var host = findHost(grid, packet.pos());
                if (host != null && validSlot(host, packet.slot())) {
                    host.clickCell(player, menu, packet.slot(), packet.value() == 1);
                    if (hasSelection && selectedPos == host.pos() && selectedSlot == packet.slot()) {
                        clearSelection();
                        lastDetailSignature = Long.MIN_VALUE;
                    }
                }
            }
            case PRIORITY -> {
                var host = findHost(grid, packet.pos());
                if (host != null && host.priority() != packet.value()) {
                    host.setPriority(packet.value());
                    lastListSignature = Long.MIN_VALUE;
                    var drives = summarize(collectHosts(grid));
                    lastListSignature = listSignature(drives);
                    PacketDistributor.sendToPlayer(player, new DriveListPacket(drives));
                }
            }
            case CHAT_COORDS -> {
                var host = findHost(grid, packet.pos());
                if (host != null) {
                    sendDriveCoordinatesToChat(player, host);
                }
                return;
            }
            case SELECT -> {
                var host = findHost(grid, packet.pos());
                if (host != null && validSlot(host, packet.slot())
                        && isWorkbenchEditable(host.getCellStack(packet.slot()))) {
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
                var host = findHost(grid, selectedPos);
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

    private static void sendDriveCoordinatesToChat(ServerPlayer player, WcwtDriveHost host) {
        BlockPos bp = host.blockPos();
        Level level = host.level();
        String dimId = level != null ? level.dimension().identifier().toString() : "minecraft:overworld";
        String coordsText = bp.getX() + ", " + bp.getY() + ", " + bp.getZ();
        boolean canTeleport = net.minecraft.commands.Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS).test(player.createCommandSourceStack());

        var coordsComponent = Component.literal("[" + coordsText + "]").withStyle(style -> {
            var styled = style.withColor(ChatFormatting.AQUA).withUnderlined(canTeleport);
            if (canTeleport) {
                String cmd = "/execute in " + dimId + " run tp @s " + bp.getX() + " " + (bp.getY() + 1) + " " + bp.getZ();
                styled = styled
                        .withClickEvent(new ClickEvent.RunCommand(cmd))
                        .withHoverEvent(new HoverEvent.ShowText(
                                Component.translatable("gui.wcwt.drive.tp_hover", dimId)));
            } else {
                styled = styled
                        .withClickEvent(new ClickEvent.CopyToClipboard(coordsText))
                        .withHoverEvent(new HoverEvent.ShowText(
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

    private void editSelected(IGrid grid, WcwtDriveHost.CellEdit edit) {
        if (!hasSelection) {
            return;
        }
        var host = findHost(grid, selectedPos);
        if (host == null || !validSlot(host, selectedSlot)) {
            clearSelection();
            return;
        }
        if (!isWorkbenchEditable(host.getCellStack(selectedSlot))) {
            clearSelection();
            return;
        }
        host.editCell(selectedSlot, edit);
    }

    private void rememberKeptConfig(IGrid grid) {
        if (!copyKeep || !hasSelection) {
            return;
        }
        var host = findHost(grid, selectedPos);
        if (host == null || !validSlot(host, selectedSlot)) {
            return;
        }
        var stack = host.getCellStack(selectedSlot);
        if (isWorkbenchEditable(stack) && stack.getItem() instanceof ICellWorkbenchItem cwi) {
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
        var host = findHost(grid, selectedPos);
        if (host == null || !validSlot(host, selectedSlot)) {
            return null;
        }
        var stack = host.getCellStack(selectedSlot);
        if (!isWorkbenchEditable(stack) || !(stack.getItem() instanceof ICellWorkbenchItem cwi)) {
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

    private static boolean validSlot(WcwtDriveHost host, int slot) {
        return slot >= 0 && slot < host.totalSlots();
    }

    @Nullable
    private static WcwtDriveHost findHost(IGrid grid, long pos) {
        for (var drive : grid.getMachines(DriveBlockEntity.class)) {
            if (!drive.isRemoved() && drive.getBlockPos().asLong() == pos) {
                return new Ae2DriveHost(drive);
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
                    return new Ae2DriveHost(drive);
                }
            }
        }
        return NeoEcoDriveCompat.findHost(grid, pos);
    }

    private static List<WcwtDriveHost> collectHosts(IGrid grid) {
        var hosts = new ArrayList<WcwtDriveHost>();
        var seenPositions = new HashSet<Long>();
        for (var drive : grid.getMachines(DriveBlockEntity.class)) {
            if (!drive.isRemoved() && seenPositions.add(drive.getBlockPos().asLong())) {
                hosts.add(new Ae2DriveHost(drive));
            }
        }
        for (var machineClass : grid.getMachineClasses()) {
            if (!DriveBlockEntity.class.isAssignableFrom(machineClass)
                    || machineClass == DriveBlockEntity.class) {
                continue;
            }
            for (var node : grid.getMachineNodes(machineClass)) {
                if (node.getOwner() instanceof DriveBlockEntity drive && !drive.isRemoved()
                        && seenPositions.add(drive.getBlockPos().asLong())) {
                    hosts.add(new Ae2DriveHost(drive));
                }
            }
        }
        NeoEcoDriveCompat.collectHosts(grid, hosts, seenPositions);
        hosts.sort(Comparator.comparingInt(WcwtDriveHost::priority).reversed()
                .thenComparingLong(WcwtDriveHost::pos));
        return hosts;
    }

    private static List<DriveListPacket.Drive> summarize(List<WcwtDriveHost> hosts) {
        var result = new ArrayList<DriveListPacket.Drive>(hosts.size());
        for (var host : hosts) {
            if (result.size() >= DriveListPacket.MAX_DRIVES) {
                break;
            }
            int totalSlots = Math.min(Math.max(0, host.totalSlots()), DriveListPacket.MAX_CELLS_PER_DRIVE);
            if (totalSlots == 0) {
                continue;
            }
            Level level = host.level();
            String dimension = level != null ? level.dimension().identifier().toString() : "";
            String baseName = host.customName();
            ItemStack blockIcon = host.blockIcon();
            var cells = new ArrayList<DriveListPacket.Cell>(totalSlots);
            for (int slot = 0; slot < totalSlots; slot++) {
                var stack = host.getCellStack(slot);
                if (stack.isEmpty()) {
                    cells.add(DriveListPacket.Cell.EMPTY);
                    continue;
                }
                var stats = host.getCellStats(slot);
                boolean editable = isWorkbenchEditable(stack);
                List<ItemStack> upgrades = List.of();
                List<GenericStack> contentPreview = List.of();
                boolean hasMoreContent = false;
                boolean preformatted = false;
                boolean whitelist = true;
                boolean fuzzy = false;
                if (host.getCellInventory(slot) instanceof BasicCellInventory basic) {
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
                cells.add(new DriveListPacket.Cell(
                        stack.getItem(), stack.copy(), true, host.getCellState(slot).ordinal(),
                        stats.usedBytes(), stats.totalBytes(), stats.usedTypes(), stats.totalTypes(),
                        stats.infiniteFull(), editable, upgrades, contentPreview,
                        hasMoreContent, preformatted, whitelist, fuzzy));
            }
            result.add(new DriveListPacket.Drive(
                    host.pos(), baseName, dimension, host.priority(), host.isEcoDrive(),
                    blockIcon.copy(), cells));
        }
        return result;
    }

    private static long listSignature(List<DriveListPacket.Drive> drives) {
        long h = drives.size();
        for (var drive : drives) {
            h = h * 31 + drive.pos();
            h = h * 31 + drive.cells().size();
            h = h * 31 + drive.name().hashCode();
            h = h * 31 + drive.dimension().hashCode();
            h = h * 31 + drive.priority();
            h = h * 31 + (drive.ecoDrive() ? 1 : 0);
            h = h * 31 + ItemStack.hashItemAndComponents(drive.blockIcon());
            for (var cell : drive.cells()) {
                h = h * 31 + (cell.isEmpty() ? 0 : ItemStack.hashItemAndComponents(cell.stack()));
                h = h * 31 + cell.state();
                h = h * 31 + cell.usedBytes();
                h = h * 31 + cell.usedTypes();
                h = h * 31 + cell.totalBytes();
                h = h * 31 + (cell.infiniteFull() ? 1 : 0) + (cell.editable() ? 2 : 0);
            }
        }
        return h;
    }

    private static final class Ae2DriveHost implements WcwtDriveHost {
        private final DriveBlockEntity drive;

        private Ae2DriveHost(DriveBlockEntity drive) {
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
            boolean infiniteFull = isInfiniteOrFullState(stack, drive.getCellStatus(slot));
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
            if (!isWorkbenchEditable(current) || !(current.getItem() instanceof ICellWorkbenchItem cwi)) {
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
}
