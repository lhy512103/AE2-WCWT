package com.lhy.wcwt.network;

import appeng.api.config.IncludeExclude;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.StorageCells;
import appeng.me.cells.BasicCellInventory;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.client.WirelessComprehensiveWorkTerminalScreen;
import com.lhy.wcwt.client.gui.WcwtDrivePrioritySubScreen;
import com.lhy.wcwt.drive.DriveHost.CellStats;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * Server -> client: the drives on the terminal's grid (ME Drive, Extended Drive, optional Neo ECO AE storage systems).
 * The first packet after opening the panel is {@code complete}. Later ones only contain drives that changed, and in
 * those only the cells that changed.
 */
public record DriveListPacket(boolean complete, List<Long> removed, List<Drive> drives)
        implements CustomPacketPayload {
    public static final int MAX_DRIVES = 512;
    public static final int MAX_CELLS_PER_DRIVE = 128;
    private static final int MAX_NAME_LENGTH = 64;
    private static final int MAX_DIMENSION_LENGTH = 96;
    private static final int MAX_SUMMARY_STACKS = 8;
    /** Once a packet has grown to this size, the remaining cells are sent without their contents. */
    private static final int STACK_BYTE_BUDGET = 512 * 1024;

    private enum CellKind { EMPTY, UNCHANGED, FULL, SUMMARY }

    private static final StreamCodec<RegistryFriendlyByteBuf, Item> ITEM_CODEC = ByteBufCodecs.registry(Registries.ITEM);

    public static final Type<DriveListPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(WcwtMod.MOD_ID, "drive_list"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DriveListPacket> STREAM_CODEC =
            StreamCodec.of(DriveListPacket::write, DriveListPacket::read);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Applies this packet to the drives the client knows. */
    public List<Drive> applyTo(List<Drive> known) {
        var result = new LinkedHashMap<Long, Drive>();
        if (!complete) {
            for (var drive : known) {
                result.put(drive.pos(), drive);
            }
            removed.forEach(result::remove);
        }
        for (var drive : drives) {
            result.put(drive.pos(), drive.withUnchangedCellsOf(result.get(drive.pos())));
        }
        return List.copyOf(result.values());
    }

    public record Drive(long pos, String name, String dimension, int priority, boolean ecoDrive,
                        ItemStack blockIcon, List<Cell> cells) {
        public Drive withPriority(int newPriority) {
            return new Drive(pos, name, dimension, newPriority, ecoDrive, blockIcon, cells);
        }

        private Drive withUnchangedCellsOf(@Nullable Drive previous) {
            var merged = new ArrayList<Cell>(cells.size());
            for (int slot = 0; slot < cells.size(); slot++) {
                var cell = cells.get(slot);
                if (cell == Cell.UNCHANGED) {
                    cell = previous != null && slot < previous.cells.size() ? previous.cells.get(slot) : Cell.EMPTY;
                }
                merged.add(cell);
            }
            return new Drive(pos, name, dimension, priority, ecoDrive, blockIcon, merged);
        }
    }

    /** @param summary what the tooltip needs if the packet had no room for the contents of the cell */
    public record Cell(ItemStack stack, CellStats stats, boolean editable, @Nullable CellSummary summary) {
        public static final Cell EMPTY = new Cell(ItemStack.EMPTY, CellStats.EMPTY, false, null);
        /** Stands for the cell of an earlier packet. */
        public static final Cell UNCHANGED = new Cell(ItemStack.EMPTY, CellStats.EMPTY, false, null);

        public boolean isEmpty() {
            return stack.isEmpty();
        }
    }

    public record CellSummary(List<ItemStack> upgrades, List<GenericStack> contents, boolean hasMoreContent,
                              boolean preformatted, boolean whitelist, boolean fuzzy) {
        private static final int SHOWN_CONTENTS = 5;
        private static final CellSummary NONE = new CellSummary(List.of(), List.of(), false, false, true, false);

        static CellSummary of(ItemStack stack) {
            if (!(StorageCells.getCellInventory(stack, null) instanceof BasicCellInventory cell)) {
                return NONE;
            }
            var upgrades = new ArrayList<ItemStack>();
            for (var upgrade : cell.getUpgradesInventory()) {
                if (!upgrade.isEmpty() && upgrades.size() < MAX_SUMMARY_STACKS) {
                    upgrades.add(upgrade.copyWithCount(1));
                }
            }
            boolean whitelist = cell.getPartitionListMode() == IncludeExclude.WHITELIST;
            var available = cell.getAvailableStacks();
            var contents = new ArrayList<GenericStack>();
            for (var entry : available) {
                contents.add(new GenericStack(entry.getKey(), entry.getLongValue()));
            }
            var config = cell.getConfigInventory();
            if (whitelist && config != null) {
                for (int i = 0; i < config.size() && contents.size() <= SHOWN_CONTENTS; i++) {
                    var key = config.getKey(i);
                    if (key != null && available.get(key) <= 0) {
                        contents.add(new GenericStack(key, 0));
                    }
                }
            }
            contents.sort(Comparator.comparingLong(GenericStack::amount).reversed());
            boolean more = contents.size() > SHOWN_CONTENTS;
            return new CellSummary(upgrades, more ? contents.subList(0, SHOWN_CONTENTS) : contents, more,
                    cell.isPreformatted(), whitelist, cell.isFuzzy());
        }
    }

    private static void write(RegistryFriendlyByteBuf buf, DriveListPacket packet) {
        int packetStart = buf.writerIndex();
        buf.writeBoolean(packet.complete);
        buf.writeVarInt(packet.removed.size());
        packet.removed.forEach(buf::writeLong);
        buf.writeVarInt(packet.drives.size());
        for (var drive : packet.drives) {
            buf.writeLong(drive.pos());
            buf.writeUtf(WcwtPacketLimits.truncate(drive.name(), MAX_NAME_LENGTH), MAX_NAME_LENGTH);
            buf.writeUtf(WcwtPacketLimits.truncate(drive.dimension(), MAX_DIMENSION_LENGTH), MAX_DIMENSION_LENGTH);
            buf.writeInt(drive.priority());
            buf.writeBoolean(drive.ecoDrive());
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, drive.blockIcon());
            buf.writeVarInt(drive.cells().size());
            for (var cell : drive.cells()) {
                writeCell(buf, cell, buf.writerIndex() - packetStart < STACK_BYTE_BUDGET);
            }
        }
    }

    private static void writeCell(RegistryFriendlyByteBuf buf, Cell cell, boolean withContents) {
        if (cell.isEmpty()) {
            buf.writeEnum(cell == Cell.UNCHANGED ? CellKind.UNCHANGED : CellKind.EMPTY);
            return;
        }
        buf.writeEnum(withContents ? CellKind.FULL : CellKind.SUMMARY);
        buf.writeVarLong(cell.stats().usedBytes());
        buf.writeVarLong(cell.stats().totalBytes());
        buf.writeVarLong(cell.stats().usedTypes());
        buf.writeVarLong(cell.stats().totalTypes());
        buf.writeBoolean(cell.stats().infiniteFull());
        buf.writeBoolean(cell.editable());
        if (withContents) {
            ItemStack.STREAM_CODEC.encode(buf, cell.stack());
            return;
        }
        ITEM_CODEC.encode(buf, cell.stack().getItem());
        var summary = CellSummary.of(cell.stack());
        buf.writeVarInt(summary.upgrades().size());
        summary.upgrades().forEach(upgrade -> ItemStack.STREAM_CODEC.encode(buf, upgrade));
        buf.writeVarInt(summary.contents().size());
        summary.contents().forEach(content -> GenericStack.STREAM_CODEC.encode(buf, content));
        buf.writeBoolean(summary.hasMoreContent());
        buf.writeBoolean(summary.preformatted());
        buf.writeBoolean(summary.whitelist());
        buf.writeBoolean(summary.fuzzy());
    }

    private static DriveListPacket read(RegistryFriendlyByteBuf buf) {
        boolean complete = buf.readBoolean();
        int removedCount = WcwtPacketLimits.readCount(buf, MAX_DRIVES, "removed drive");
        var removed = new ArrayList<Long>(removedCount);
        for (int i = 0; i < removedCount; i++) {
            removed.add(buf.readLong());
        }
        int count = WcwtPacketLimits.readCount(buf, MAX_DRIVES, "drive");
        var drives = new ArrayList<Drive>(count);
        for (int i = 0; i < count; i++) {
            long pos = buf.readLong();
            String name = buf.readUtf(MAX_NAME_LENGTH);
            String dimension = buf.readUtf(MAX_DIMENSION_LENGTH);
            int priority = buf.readInt();
            boolean ecoDrive = buf.readBoolean();
            ItemStack blockIcon = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
            int cellCount = WcwtPacketLimits.readCount(buf, MAX_CELLS_PER_DRIVE, "drive cell");
            var cells = new ArrayList<Cell>(cellCount);
            for (int slot = 0; slot < cellCount; slot++) {
                cells.add(readCell(buf));
            }
            drives.add(new Drive(pos, name, dimension, priority, ecoDrive, blockIcon, cells));
        }
        return new DriveListPacket(complete, removed, drives);
    }

    private static Cell readCell(RegistryFriendlyByteBuf buf) {
        var kind = WcwtPacketLimits.readEnum(buf, CellKind.values(), "drive cell kind");
        if (kind == CellKind.EMPTY || kind == CellKind.UNCHANGED) {
            return kind == CellKind.EMPTY ? Cell.EMPTY : Cell.UNCHANGED;
        }
        var stats = new CellStats(buf.readVarLong(), buf.readVarLong(), buf.readVarLong(), buf.readVarLong(),
                buf.readBoolean());
        boolean editable = buf.readBoolean();
        if (kind == CellKind.FULL) {
            return new Cell(ItemStack.STREAM_CODEC.decode(buf), stats, editable, null);
        }
        var stack = new ItemStack(ITEM_CODEC.decode(buf));
        int upgradeCount = WcwtPacketLimits.readCount(buf, MAX_SUMMARY_STACKS, "drive cell upgrade");
        var upgrades = new ArrayList<ItemStack>(upgradeCount);
        for (int i = 0; i < upgradeCount; i++) {
            upgrades.add(ItemStack.STREAM_CODEC.decode(buf));
        }
        int contentCount = WcwtPacketLimits.readCount(buf, MAX_SUMMARY_STACKS, "drive cell content");
        var contents = new ArrayList<GenericStack>(contentCount);
        for (int i = 0; i < contentCount; i++) {
            contents.add(GenericStack.STREAM_CODEC.decode(buf));
        }
        return new Cell(stack, stats, editable, new CellSummary(upgrades, contents, buf.readBoolean(),
                buf.readBoolean(), buf.readBoolean(), buf.readBoolean()));
    }

    public static void handle(DriveListPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> handleClient(packet));
    }

    @OnlyIn(Dist.CLIENT)
    private static void handleClient(DriveListPacket packet) {
        var screen = Minecraft.getInstance().screen;
        if (screen instanceof WirelessComprehensiveWorkTerminalScreen terminal) {
            terminal.updateDriveList(packet);
        } else if (screen instanceof WcwtDrivePrioritySubScreen sub) {
            sub.getParent().updateDriveList(packet);
        }
    }
}
