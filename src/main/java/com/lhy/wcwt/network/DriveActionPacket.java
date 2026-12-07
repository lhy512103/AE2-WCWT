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
import org.jetbrains.annotations.Nullable;

/**
 * Client → server: one player action in the drive panel. Workbench actions apply to the cell the server has
 * recorded as selected, so {@code pos}/{@code slot} only matter where noted.
 * <ul>
 *   <li>CELL_CLICK: pos, slot = drive cell slot, value = 0 click / 1 shift-click</li>
 *   <li>PRIORITY: pos, value = new priority</li>
 *   <li>SELECT: pos, slot</li>
 *   <li>CONFIG_SET: slot = config index, key (null clears)</li>
 *   <li>UPGRADE_CLICK: slot = upgrade index</li>
 *   <li>FUZZY: value = +1 next / -1 previous</li>
 * </ul>
 */
public record DriveActionPacket(Action action, long pos, int slot, int value, @Nullable AEKey key)
        implements CustomPacketPayload {

    public enum Action {
        CELL_CLICK,
        PRIORITY,
        SELECT,
        DESELECT,
        PARTITION,
        CLEAR,
        COPY_MODE,
        FUZZY,
        CONFIG_SET,
        UPGRADE_CLICK,
        CHAT_COORDS,
        COMPRESSION_CUTOFF
    }

    /** A hand-paced client never gets near this; it only stops a flood. */
    private static final int ACTIONS_PER_TICK = 10;

    public static final Type<DriveActionPacket> TYPE =
            new Type<>(com.lhy.wcwt.util.ResourceLocationCompat.id(WcwtMod.MOD_ID, "drive_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DriveActionPacket> STREAM_CODEC =
            StreamCodec.of(DriveActionPacket::write, DriveActionPacket::read);

    public static DriveActionPacket of(Action action) {
        return new DriveActionPacket(action, 0L, 0, 0, null);
    }

    private static void write(RegistryFriendlyByteBuf buf, DriveActionPacket p) {
        buf.writeVarInt(p.action.ordinal());
        buf.writeLong(p.pos);
        buf.writeVarInt(p.slot);
        buf.writeVarInt(p.value);
        AEKey.writeOptionalKey(buf, p.key);
    }

    private static DriveActionPacket read(RegistryFriendlyByteBuf buf) {
        var action = WcwtPacketLimits.readEnum(buf, Action.values(), "drive action");
        return new DriveActionPacket(action, buf.readLong(), buf.readVarInt(), buf.readVarInt(),
                AEKey.readOptionalKey(buf));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(DriveActionPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer serverPlayer
                    && serverPlayer.containerMenu instanceof WirelessComprehensiveWorkTerminalMenu menu
                    && WcwtPacketThrottle.tryAcquire(serverPlayer, "drive_action", ACTIONS_PER_TICK)) {
                menu.handleDriveAction(serverPlayer, packet);
            }
        });
    }
}
