package com.lhy.wcwt.network;

import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.client.WirelessComprehensiveWorkTerminalScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Server → client: compact summary of every ME drive on the terminal's grid.
 * Only the cell item id and usage numbers are sent, never the cell stack itself (its stored-items
 * component can be huge). The server sends this only when the summary signature changes.
 */
public record DriveListPacket(List<Drive> drives) implements CustomPacketPayload {
    public static final int MAX_DRIVES = 512;
    public static final int CELLS_PER_DRIVE = 10;
    public static final int MAX_NAME_LENGTH = 64;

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
        buf.writeVarInt(packet.drives.size());
        for (var drive : packet.drives) {
            buf.writeLong(drive.pos());
            buf.writeUtf(WcwtPacketLimits.truncate(drive.name(), MAX_NAME_LENGTH), MAX_NAME_LENGTH);
            buf.writeInt(drive.priority());
            for (int i = 0; i < CELLS_PER_DRIVE; i++) {
                Cell cell = i < drive.cells().size() ? drive.cells().get(i) : Cell.EMPTY;
                buf.writeBoolean(cell.item() != null);
                if (cell.item() != null) {
                    ITEM_CODEC.encode(buf, cell.item());
                    buf.writeVarInt(cell.state());
                    buf.writeVarLong(cell.usedBytes());
                    buf.writeVarLong(cell.totalBytes());
                    buf.writeVarLong(cell.usedTypes());
                    buf.writeVarLong(cell.totalTypes());
                }
            }
        }
    }

    private static DriveListPacket read(RegistryFriendlyByteBuf buf) {
        int count = WcwtPacketLimits.readCount(buf, MAX_DRIVES, "drive");
        var drives = new ArrayList<Drive>(count);
        for (int d = 0; d < count; d++) {
            long pos = buf.readLong();
            String name = buf.readUtf(MAX_NAME_LENGTH);
            int priority = buf.readInt();
            var cells = new ArrayList<Cell>(CELLS_PER_DRIVE);
            for (int i = 0; i < CELLS_PER_DRIVE; i++) {
                if (!buf.readBoolean()) {
                    cells.add(Cell.EMPTY);
                    continue;
                }
                Item item = ITEM_CODEC.decode(buf);
                int state = buf.readVarInt();
                cells.add(new Cell(item, state, buf.readVarLong(), buf.readVarLong(), buf.readVarLong(),
                        buf.readVarLong()));
            }
            drives.add(new Drive(pos, name, priority, cells));
        }
        return new DriveListPacket(drives);
    }

    public static void handle(DriveListPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> handleClient(packet));
    }

    @OnlyIn(Dist.CLIENT)
    private static void handleClient(DriveListPacket packet) {
        if (Minecraft.getInstance().screen instanceof WirelessComprehensiveWorkTerminalScreen screen) {
            screen.updateDriveList(packet.drives());
        }
    }

    public record Drive(long pos, String name, int priority, List<Cell> cells) {
    }

    /** {@code state} is a {@link appeng.api.storage.cells.CellState} ordinal; usage is 0 for non-basic cells. */
    public record Cell(@Nullable Item item, int state, long usedBytes, long totalBytes, long usedTypes,
                       long totalTypes) {
        public static final Cell EMPTY = new Cell(null, 0, 0, 0, 0, 0);

        public boolean isEmpty() {
            return item == null;
        }
    }
}
