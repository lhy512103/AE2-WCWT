package com.lhy.wcwt.network;

import appeng.api.stacks.AEKey;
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
 * Client -> server: import JEI/EMI bookmarked keys into the selected cell's workbench config inventory.
 */
public record DriveImportBookmarksPacket(List<AEKey> keys) implements CustomPacketPayload {
    public static final int MAX_KEYS = DriveCellDetailPacket.MAX_CONFIG;

    public static final Type<DriveImportBookmarksPacket> TYPE =
            new Type<>(com.lhy.wcwt.util.ResourceLocationCompat.id(WcwtMod.MOD_ID, "drive_import_bookmarks"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DriveImportBookmarksPacket> STREAM_CODEC =
            StreamCodec.of(DriveImportBookmarksPacket::write, DriveImportBookmarksPacket::read);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static void write(RegistryFriendlyByteBuf buf, DriveImportBookmarksPacket packet) {
        int count = Math.min(packet.keys.size(), MAX_KEYS);
        buf.writeVarInt(count);
        for (int i = 0; i < count; i++) {
            AEKey.writeOptionalKey(buf, packet.keys.get(i));
        }
    }

    private static DriveImportBookmarksPacket read(RegistryFriendlyByteBuf buf) {
        int count = WcwtPacketLimits.readCount(buf, MAX_KEYS, "drive import bookmarks");
        var keys = new ArrayList<AEKey>(count);
        for (int i = 0; i < count; i++) {
            AEKey key = AEKey.readOptionalKey(buf);
            if (key != null) {
                keys.add(key);
            }
        }
        return new DriveImportBookmarksPacket(keys);
    }

    public static void handle(DriveImportBookmarksPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer serverPlayer
                    && serverPlayer.containerMenu instanceof WirelessComprehensiveWorkTerminalMenu menu
                    && WcwtPacketThrottle.tryAcquire(serverPlayer, "drive_import_bookmarks", 4)) {
                menu.handleDriveImportBookmarks(serverPlayer, packet);
            }
        });
    }
}
