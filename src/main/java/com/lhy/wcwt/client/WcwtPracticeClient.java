package com.lhy.wcwt.client;

import com.lhy.wcwt.network.WcwtPracticePacket;
import com.lhy.wcwt.practice.WcwtPractice;
import com.lhy.wcwt.practice.WcwtPracticeStep;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class WcwtPracticeClient {
    private static final WcwtPracticePacket.State INACTIVE =
            new WcwtPracticePacket.State(WcwtPracticeStep.INACTIVE, "", "");
    private static WcwtPracticePacket.State state = INACTIVE;

    private WcwtPracticeClient() {
    }

    public static void receive(WcwtPracticePacket.State update, IPayloadContext context) {
        state = update;
    }

    static void clear() {
        state = INACTIVE;
    }

    public static WcwtPracticePacket.State state() {
        return inRoom() ? state : INACTIVE;
    }

    public static boolean inRoom() {
        var level = Minecraft.getInstance().level;
        return level != null && level.dimension().equals(WcwtPractice.DIMENSION);
    }

    public static String resolveSearch(String search) {
        var current = state();
        return current.search().equals(search) && !current.target().isEmpty() ? current.target() : search;
    }

    static void renderHud(GuiGraphics graphics, DeltaTracker deltaTracker) {
        var minecraft = Minecraft.getInstance();
        if (minecraft.screen != null || state().step() == WcwtPracticeStep.INACTIVE) {
            return;
        }
        var lines = minecraft.font.split(Component.translatable("gui.wcwt.practice.reopen"), 220);
        int y = 8;
        for (var line : lines) {
            graphics.drawString(minecraft.font, line, 8, y, 0xFFFFD483, true);
            y += 10;
        }
    }
}
