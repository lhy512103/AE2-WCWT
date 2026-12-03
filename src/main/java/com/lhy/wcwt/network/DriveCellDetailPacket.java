package com.lhy.wcwt.network;

import appeng.api.stacks.AEKey;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.client.WirelessComprehensiveWorkTerminalScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Server -> client: the single cell open in the drive workbench drawer. Sent only while a cell is selected and
 * only when its config, upgrades, modes, cutoff or usage change. {@code slot < 0} means the drawer has nothing to edit.
 * {@code config} entries may be null (empty filter slot).
 */
public record DriveCellDetailPacket(long pos, int slot, ItemStack cellStack, List<AEKey> config,
                                    List<ItemStack> upgrades, int fuzzyMode, boolean fuzzyAvailable,
                                    boolean copyKeep, long usedBytes, long totalBytes, long usedTypes,
                                    long totalTypes, boolean infiniteFull, ItemStack compressionCutoffItem)
        implements CustomPacketPayload {
    public static final int MAX_CONFIG = 63;
    public static final int MAX_UPGRADES = 8;

    public static final Type<DriveCellDetailPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(WcwtMod.MOD_ID, "drive_cell_detail"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DriveCellDetailPacket> STREAM_CODEC =
            StreamCodec.of(DriveCellDetailPacket::write, DriveCellDetailPacket::read);

    public static DriveCellDetailPacket closed() {
        return new DriveCellDetailPacket(0L, -1, ItemStack.EMPTY, List.of(), List.of(),
                0, false, false, 0, 0, 0, 0, false, ItemStack.EMPTY);
    }

    public boolean isClosed() {
        return slot < 0;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static void write(RegistryFriendlyByteBuf buf, DriveCellDetailPacket p) {
        buf.writeLong(p.pos);
        buf.writeVarInt(p.slot);
        if (p.slot < 0) {
            return;
        }
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, p.cellStack);
        int configCount = Math.min(p.config.size(), MAX_CONFIG);
        buf.writeVarInt(configCount);
        for (int i = 0; i < configCount; i++) {
            AEKey.writeOptionalKey(buf, p.config.get(i));
        }
        int upgradeCount = Math.min(p.upgrades.size(), MAX_UPGRADES);
        buf.writeVarInt(upgradeCount);
        for (int i = 0; i < upgradeCount; i++) {
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, p.upgrades.get(i));
        }
        buf.writeVarInt(p.fuzzyMode);
        buf.writeBoolean(p.fuzzyAvailable);
        buf.writeBoolean(p.copyKeep);
        buf.writeVarLong(p.usedBytes);
        buf.writeVarLong(p.totalBytes);
        buf.writeVarLong(p.usedTypes);
        buf.writeVarLong(p.totalTypes);
        buf.writeBoolean(p.infiniteFull);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, p.compressionCutoffItem);
    }

    private static DriveCellDetailPacket read(RegistryFriendlyByteBuf buf) {
        long pos = buf.readLong();
        int slot = buf.readVarInt();
        if (slot < 0) {
            return closed();
        }
        ItemStack cellStack = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
        int configCount = WcwtPacketLimits.readCount(buf, MAX_CONFIG, "drive cell config");
        var config = new ArrayList<AEKey>(configCount);
        for (int i = 0; i < configCount; i++) {
            config.add(AEKey.readOptionalKey(buf));
        }
        int upgradeCount = WcwtPacketLimits.readCount(buf, MAX_UPGRADES, "drive cell upgrade");
        var upgrades = new ArrayList<ItemStack>(upgradeCount);
        for (int i = 0; i < upgradeCount; i++) {
            upgrades.add(ItemStack.OPTIONAL_STREAM_CODEC.decode(buf));
        }
        int fuzzy = buf.readVarInt();
        boolean fuzzyAvailable = buf.readBoolean();
        boolean copyKeep = buf.readBoolean();
        long usedBytes = buf.readVarLong();
        long totalBytes = buf.readVarLong();
        long usedTypes = buf.readVarLong();
        long totalTypes = buf.readVarLong();
        boolean infiniteFull = buf.readBoolean();
        ItemStack cutoff = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
        return new DriveCellDetailPacket(pos, slot, cellStack, config, upgrades, fuzzy, fuzzyAvailable, copyKeep,
                usedBytes, totalBytes, usedTypes, totalTypes, infiniteFull, cutoff);
    }

    public static void handle(DriveCellDetailPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> handleClient(packet));
    }

    @OnlyIn(Dist.CLIENT)
    private static void handleClient(DriveCellDetailPacket packet) {
        if (Minecraft.getInstance().screen instanceof WirelessComprehensiveWorkTerminalScreen screen) {
            screen.updateDriveCellDetail(packet);
        }
    }
}
