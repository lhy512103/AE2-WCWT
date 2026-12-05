package com.lhy.wcwt.network;

import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.lhy.wcwt.practice.WcwtPractice;
import com.lhy.wcwt.practice.WcwtPracticeChapter;
import com.lhy.wcwt.practice.WcwtPracticeStep;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class WcwtPracticePacket {
    private WcwtPracticePacket() {
    }

    public record Request(Action action, boolean recipeViewer, String source, String target,
                          WcwtPracticeChapter chapter) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(Identifier.fromNamespaceAndPath(WcwtMod.MOD_ID, "practice_request"));
        private static final StreamCodec<ByteBuf, String> TEXT = ByteBufCodecs.stringUtf8(WcwtPacketLimits.MAX_SEARCH_TEXT_LENGTH);
        public static final StreamCodec<ByteBuf, Request> CODEC = StreamCodec.composite(
                WcwtPacketLimits.enumCodec(Action.values(), "practice action"), Request::action,
                ByteBufCodecs.BOOL, Request::recipeViewer,
                TEXT, Request::source, TEXT, Request::target,
                WcwtPacketLimits.enumCodec(WcwtPracticeChapter.values(), "practice chapter"), Request::chapter,
                Request::new);

        public Request(Action action, boolean recipeViewer, String source, String target) {
            this(action, recipeViewer, source, target, WcwtPracticeChapter.STORAGE);
        }

        @Override
        public Type<Request> type() {
            return TYPE;
        }

        static void handle(Request packet, IPayloadContext context) {
            if (context.player() instanceof ServerPlayer player) {
                switch (packet.action()) {
                    case START -> {
                        if (player.containerMenu instanceof WirelessComprehensiveWorkTerminalMenu) {
                            WcwtPractice.start(player, packet.recipeViewer(), packet.chapter());
                        }
                    }
                    case RESET -> WcwtPractice.reset(player);
                    case EXIT -> WcwtPractice.exit(player);
                    case MAP -> WcwtPractice.saveMapping(player, packet.source(), packet.target());
                    case CHAPTER -> WcwtPractice.selectChapter(player, packet.chapter());
                }
            }
        }
    }

    public enum Action { START, RESET, EXIT, MAP, CHAPTER }

    public record State(WcwtPracticeStep step, String search, String target) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(Identifier.fromNamespaceAndPath(WcwtMod.MOD_ID, "practice_state"));
        public static final StreamCodec<ByteBuf, State> CODEC = StreamCodec.composite(
                WcwtPacketLimits.enumCodec(WcwtPracticeStep.values(), "practice step"), State::step,
                Request.TEXT, State::search, Request.TEXT, State::target, State::new);

        @Override
        public Type<State> type() {
            return TYPE;
        }

        static void handle(State packet, IPayloadContext context) {
            context.enqueueWork(() -> com.lhy.wcwt.client.WcwtPracticeClient.receive(packet));
        }
    }
}
