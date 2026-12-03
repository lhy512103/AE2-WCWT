package com.lhy.wcwt.network;

import appeng.api.stacks.GenericStack;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.client.WirelessComprehensiveWorkTerminalScreen;
import com.lhy.wcwt.client.gui.WcwtDrivePrioritySubScreen;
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
import java.util.List;

/**
 * Server -> client: summary of ME drives (and compatible Neo ECO AE storage subsystems) on the terminal's grid.
 * Carries real cell ItemStacks within a safe packet byte budget so every mod's cell tooltip & image renders
 * automatically, falling back to compact summaries if a gigantic network approaches the budget.
 */
public record DriveListPacket(List<Drive> drives) implements CustomPacketPayload {
    public static final int MAX_DRIVES = 512;
    public static final int CELLS_PER_DRIVE = 10;
    public static final int MAX_NAME_LENGTH = 64;
    public static final int MAX_DIMENSION_LENGTH = 96;
    private static final int STACK_BYTE_BUDGET = 512 * 1024;

    private static final StreamCodec<RegistryFriendlyByteBuf, Item> ITEM_CODEC = ByteBufCodecs.registry(Registries.ITEM);

    public static final Type<DriveListPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(WcwtMod.MOD_ID, "drive_list"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DriveListPacket> STREAM_CODEC =
            StreamCodec.of(DriveListPacket::write, DriveListPacket::read);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static void write(RegistryFriendlyByteBuf buf, DriveListPacket packet) {
        int packetStart = buf.writerIndex();
        buf.writeVarInt(packet.drives.size());
        for (var drive : packet.drives) {
            buf.writeLong(drive.pos());
            buf.writeVarInt(Math.max(0, drive.slotOffset()));
            buf.writeVarInt(Math.max(0, Math.min(CELLS_PER_DRIVE, drive.slotCount())));
            buf.writeUtf(WcwtPacketLimits.truncate(drive.name(), MAX_NAME_LENGTH), MAX_NAME_LENGTH);
            buf.writeUtf(WcwtPacketLimits.truncate(drive.dimension(), MAX_DIMENSION_LENGTH), MAX_DIMENSION_LENGTH);
            buf.writeInt(drive.priority());
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, drive.blockIcon());
            for (int i = 0; i < CELLS_PER_DRIVE; i++) {
                Cell cell = i < drive.cells().size() ? drive.cells().get(i) : Cell.EMPTY;
                buf.writeBoolean(!cell.isEmpty());
                if (!cell.isEmpty()) {
                    ITEM_CODEC.encode(buf, cell.item());
                    buf.writeVarInt(cell.state());
                    buf.writeVarLong(cell.usedBytes());
                    buf.writeVarLong(cell.totalBytes());
                    buf.writeVarLong(cell.usedTypes());
                    buf.writeVarLong(cell.totalTypes());
                    buf.writeBoolean(cell.infiniteFull());
                    buf.writeBoolean(cell.editable());
                    boolean sendFullStack = !cell.stack().isEmpty()
                            && (buf.writerIndex() - packetStart) < STACK_BYTE_BUDGET;
                    buf.writeBoolean(sendFullStack);
                    if (sendFullStack) {
                        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, cell.stack());
                    } else {
                        buf.writeBoolean(cell.hasMoreContent());
                        buf.writeBoolean(cell.preformatted());
                        buf.writeBoolean(cell.whitelist());
                        buf.writeBoolean(cell.fuzzy());
                        int upCount = Math.min(cell.upgrades().size(), 8);
                        buf.writeVarInt(upCount);
                        for (int u = 0; u < upCount; u++) {
                            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, cell.upgrades().get(u));
                        }
                        int previewCount = Math.min(cell.contentPreview().size(), 8);
                        buf.writeVarInt(previewCount);
                        for (int p = 0; p < previewCount; p++) {
                            GenericStack.STREAM_CODEC.encode(buf, cell.contentPreview().get(p));
                        }
                    }
                }
            }
        }
    }

    private static DriveListPacket read(RegistryFriendlyByteBuf buf) {
        int count = WcwtPacketLimits.readCount(buf, MAX_DRIVES, "drive");
        var drives = new ArrayList<Drive>(count);
        for (int d = 0; d < count; d++) {
            long pos = buf.readLong();
            int slotOffset = Math.max(0, buf.readVarInt());
            int slotCount = Math.max(0, Math.min(CELLS_PER_DRIVE, buf.readVarInt()));
            String name = buf.readUtf(MAX_NAME_LENGTH);
            String dimension = buf.readUtf(MAX_DIMENSION_LENGTH);
            int priority = buf.readInt();
            ItemStack blockIcon = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
            var cells = new ArrayList<Cell>(CELLS_PER_DRIVE);
            for (int i = 0; i < CELLS_PER_DRIVE; i++) {
                if (!buf.readBoolean()) {
                    cells.add(Cell.EMPTY);
                    continue;
                }
                Item item = ITEM_CODEC.decode(buf);
                int state = buf.readVarInt();
                long usedBytes = buf.readVarLong();
                long totalBytes = buf.readVarLong();
                long usedTypes = buf.readVarLong();
                long totalTypes = buf.readVarLong();
                boolean infiniteFull = buf.readBoolean();
                boolean editable = buf.readBoolean();
                boolean hasFullStack = buf.readBoolean();
                if (hasFullStack) {
                    ItemStack stack = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
                    if (stack.isEmpty() && item != null) {
                        stack = new ItemStack(item);
                    }
                    cells.add(new Cell(item, stack, true, state, usedBytes, totalBytes, usedTypes, totalTypes,
                            infiniteFull, editable, List.of(), List.of(), false, false, true, false));
                } else {
                    boolean hasMoreContent = buf.readBoolean();
                    boolean preformatted = buf.readBoolean();
                    boolean whitelist = buf.readBoolean();
                    boolean fuzzy = buf.readBoolean();
                    int upCount = WcwtPacketLimits.readCount(buf, 8, "drive_cell_upgrades");
                    var upgrades = new ArrayList<ItemStack>(upCount);
                    for (int u = 0; u < upCount; u++) {
                        ItemStack up = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
                        if (!up.isEmpty()) {
                            upgrades.add(up);
                        }
                    }
                    int previewCount = WcwtPacketLimits.readCount(buf, 8, "drive_cell_preview");
                    var preview = new ArrayList<GenericStack>(previewCount);
                    for (int p = 0; p < previewCount; p++) {
                        preview.add(GenericStack.STREAM_CODEC.decode(buf));
                    }
                    cells.add(new Cell(item, item != null ? new ItemStack(item) : ItemStack.EMPTY, false,
                            state, usedBytes, totalBytes, usedTypes, totalTypes,
                            infiniteFull, editable, upgrades, preview, hasMoreContent, preformatted, whitelist, fuzzy));
                }
            }
            drives.add(new Drive(pos, slotOffset, slotCount, name, dimension, priority, blockIcon, cells));
        }
        return new DriveListPacket(drives);
    }

    public static void handle(DriveListPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> handleClient(packet));
    }

    @OnlyIn(Dist.CLIENT)
    private static void handleClient(DriveListPacket packet) {
        var screen = Minecraft.getInstance().screen;
        if (screen instanceof WirelessComprehensiveWorkTerminalScreen terminal) {
            terminal.updateDriveList(packet.drives());
        } else if (screen instanceof WcwtDrivePrioritySubScreen sub) {
            sub.getParent().updateDriveList(packet.drives());
        }
    }

    public record Drive(long pos, int slotOffset, int slotCount, String name, String dimension,
                        int priority, ItemStack blockIcon, List<Cell> cells) {
    }

    /** {@code state} is a {@link appeng.api.storage.cells.CellState} ordinal. */
    public record Cell(@Nullable Item item, ItemStack stack, boolean hasFullStack, int state,
                       long usedBytes, long totalBytes, long usedTypes, long totalTypes,
                       boolean infiniteFull, boolean editable,
                       List<ItemStack> upgrades, List<GenericStack> contentPreview,
                       boolean hasMoreContent, boolean preformatted, boolean whitelist, boolean fuzzy) {
        public static final Cell EMPTY = new Cell(null, ItemStack.EMPTY, false, 0, 0, 0, 0, 0,
                false, false, List.of(), List.of(), false, false, true, false);

        public boolean isEmpty() {
            return item == null;
        }
    }
}
