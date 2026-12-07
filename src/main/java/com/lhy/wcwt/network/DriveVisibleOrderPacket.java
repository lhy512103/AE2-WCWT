package com.lhy.wcwt.network;

import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.lhy.wcwt.compat.minecraft.network.RegistryFriendlyByteBuf;
import com.lhy.wcwt.compat.minecraft.network.codec.StreamCodec;
import com.lhy.wcwt.compat.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Client -> server: ordered list of drive positions currently displayed in the drive panel (in-viewport drives first,
 * then remaining filtered drives) so Shift-clicking a storage cell prefers inserting into a visible compatible drive.
 */
public record DriveVisibleOrderPacket(List<Long> positions) implements CustomPacketPayload {
    public static final Type<DriveVisibleOrderPacket> TYPE =
            new Type<>(com.lhy.wcwt.util.ResourceLocationCompat.id(WcwtMod.MOD_ID, "drive_visible_order"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DriveVisibleOrderPacket> STREAM_CODEC =
            StreamCodec.of(DriveVisibleOrderPacket::write, DriveVisibleOrderPacket::read);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static void write(RegistryFriendlyByteBuf buf, DriveVisibleOrderPacket packet) {
        int count = Math.min(packet.positions.size(), DriveListPacket.MAX_DRIVES);
        buf.writeVarInt(count);
        for (int i = 0; i < count; i++) {
            buf.writeLong(packet.positions.get(i));
        }
    }

    private static DriveVisibleOrderPacket read(RegistryFriendlyByteBuf buf) {
        int count = WcwtPacketLimits.readCount(buf, DriveListPacket.MAX_DRIVES, "drive visible order");
        var list = new ArrayList<Long>(count);
        for (int i = 0; i < count; i++) {
            list.add(buf.readLong());
        }
        return new DriveVisibleOrderPacket(list);
    }

    public static void handle(DriveVisibleOrderPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer serverPlayer
                    && serverPlayer.containerMenu instanceof WirelessComprehensiveWorkTerminalMenu menu
                    && WcwtPacketThrottle.tryAcquire(serverPlayer, "drive_visible_order", 10)) {
                menu.handleDriveVisibleOrder(packet);
            }
        });
    }
}
