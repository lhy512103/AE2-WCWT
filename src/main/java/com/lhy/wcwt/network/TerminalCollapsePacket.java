package com.lhy.wcwt.network;

import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.compat.minecraft.network.codec.ByteBufCodecs;
import com.lhy.wcwt.compat.minecraft.network.codec.StreamCodec;
import com.lhy.wcwt.compat.minecraft.network.protocol.common.custom.CustomPacketPayload;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import io.netty.buffer.ByteBuf;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record TerminalCollapsePacket(int containerId, boolean collapsed) implements CustomPacketPayload {
    public static final Type<TerminalCollapsePacket> TYPE =
            new Type<>(com.lhy.wcwt.util.ResourceLocationCompat.id(WcwtMod.MOD_ID, "terminal_collapse"));

    public static final StreamCodec<ByteBuf, TerminalCollapsePacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT,
            TerminalCollapsePacket::containerId,
            ByteBufCodecs.BOOL,
            TerminalCollapsePacket::collapsed,
            TerminalCollapsePacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(TerminalCollapsePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player().containerMenu instanceof WirelessComprehensiveWorkTerminalMenu menu
                    && menu.containerId == packet.containerId()) {
                menu.setTerminalCollapsed(packet.collapsed());
            }
        });
    }
}
