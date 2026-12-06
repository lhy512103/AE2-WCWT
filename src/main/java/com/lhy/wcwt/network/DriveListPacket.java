package com.lhy.wcwt.network;

import appeng.api.stacks.GenericStack;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.compat.minecraft.network.RegistryFriendlyByteBuf;
import com.lhy.wcwt.compat.minecraft.network.codec.StreamCodec;
import com.lhy.wcwt.compat.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Server -> client: summary of every storage drive host (ME Drive, Extended Drive, optional Neo ECO AE
 * storage subsystem) on the terminal's grid. Each physical drive/subsystem is sent as one variable-sized
 * group containing its exact slot count.
 */
public record DriveListPacket(List<Drive> drives) implements CustomPacketPayload {
    public static final int MAX_DRIVES = 512;
    public static final int MAX_CELLS_PER_DRIVE = 128;
    public static final int MAX_NAME_LENGTH = 64;
    public static final int MAX_DIMENSION_LENGTH = 96;
    private static final int STACK_BYTE_BUDGET = 512 * 1024;

    public static final Type<DriveListPacket> TYPE =
            new Type<>(com.lhy.wcwt.util.ResourceLocationCompat.id(WcwtMod.MOD_ID, "drive_list"));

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
            buf.writeUtf(WcwtPacketLimits.truncate(drive.name(), MAX_NAME_LENGTH), MAX_NAME_LENGTH);
            buf.writeUtf(WcwtPacketLimits.truncate(drive.dimension(), MAX_DIMENSION_LENGTH), MAX_DIMENSION_LENGTH);
            buf.writeInt(drive.priority());
            buf.writeBoolean(drive.ecoDrive());
            buf.writeItem(drive.blockIcon());
            int cellCount = Math.min(drive.cells().size(), MAX_CELLS_PER_DRIVE);
            buf.writeVarInt(cellCount);
            for (int i = 0; i < cellCount; i++) {
                Cell cell = drive.cells().get(i);
                buf.writeBoolean(!cell.isEmpty());
                if (!cell.isEmpty()) {
                    buf.writeId(net.minecraft.core.registries.BuiltInRegistries.ITEM, cell.item());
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
                        buf.writeItem(cell.stack());
                    } else {
                        buf.writeBoolean(cell.hasMoreContent());
                        buf.writeBoolean(cell.preformatted());
                        buf.writeBoolean(cell.whitelist());
                        buf.writeBoolean(cell.fuzzy());
                        int upCount = Math.min(cell.upgrades().size(), 8);
                        buf.writeVarInt(upCount);
                        for (int u = 0; u < upCount; u++) {
                            buf.writeItem(cell.upgrades().get(u));
                        }
                        int previewCount = Math.min(cell.contentPreview().size(), 8);
                        buf.writeVarInt(previewCount);
                        for (int p = 0; p < previewCount; p++) {
                            GenericStack.writeBuffer(cell.contentPreview().get(p), buf);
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
            String name = buf.readUtf(MAX_NAME_LENGTH);
            String dimension = buf.readUtf(MAX_DIMENSION_LENGTH);
            int priority = buf.readInt();
            boolean ecoDrive = buf.readBoolean();
            ItemStack blockIcon = buf.readItem();
            int cellCount = WcwtPacketLimits.readCount(buf, MAX_CELLS_PER_DRIVE, "drive_cells");
            var cells = new ArrayList<Cell>(cellCount);
            for (int i = 0; i < cellCount; i++) {
                if (!buf.readBoolean()) {
                    cells.add(Cell.EMPTY);
                    continue;
                }
                Item item = buf.readById(net.minecraft.core.registries.BuiltInRegistries.ITEM);
                int state = buf.readVarInt();
                long usedBytes = buf.readVarLong();
                long totalBytes = buf.readVarLong();
                long usedTypes = buf.readVarLong();
                long totalTypes = buf.readVarLong();
                boolean infiniteFull = buf.readBoolean();
                boolean editable = buf.readBoolean();
                boolean hasFullStack = buf.readBoolean();
                if (hasFullStack) {
                    ItemStack stack = buf.readItem();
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
                        ItemStack up = buf.readItem();
                        if (!up.isEmpty()) {
                            upgrades.add(up);
                        }
                    }
                    int previewCount = WcwtPacketLimits.readCount(buf, 8, "drive_cell_preview");
                    var preview = new ArrayList<GenericStack>(previewCount);
                    for (int p = 0; p < previewCount; p++) {
                        preview.add(GenericStack.readBuffer(buf));
                    }
                    cells.add(new Cell(item, item != null ? new ItemStack(item) : ItemStack.EMPTY, false,
                            state, usedBytes, totalBytes, usedTypes, totalTypes,
                            infiniteFull, editable, upgrades, preview, hasMoreContent, preformatted, whitelist, fuzzy));
                }
            }
            drives.add(new Drive(pos, name, dimension, priority, ecoDrive, blockIcon, cells));
        }
        return new DriveListPacket(drives);
    }

    public static void handle(DriveListPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> com.lhy.wcwt.client.WcwtClientNetworkHandler.handleDriveList(packet)));
    }

    public record Drive(long pos, String name, String dimension, int priority, boolean ecoDrive,
                        ItemStack blockIcon, List<Cell> cells) {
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
