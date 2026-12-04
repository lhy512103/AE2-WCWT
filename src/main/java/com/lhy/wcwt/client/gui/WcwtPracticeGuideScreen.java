package com.lhy.wcwt.client.gui;

import com.lhy.wcwt.client.WcwtPracticeClient;
import com.lhy.wcwt.compat.plus.PlusPresence;
import com.lhy.wcwt.network.WcwtPracticePacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;

public final class WcwtPracticeGuideScreen extends Screen {
    private final Screen parent;
    private final Runnable reference;
    private final boolean classroom;
    private final boolean recipeViewer;
    private int textTop;
    private Component description;

    public WcwtPracticeGuideScreen(Screen parent, Runnable reference) {
        super(Component.translatable("gui.wcwt.top_action.guide"));
        this.parent = parent;
        this.reference = reference;
        this.classroom = WcwtPracticeClient.inRoom();
        this.recipeViewer = ModList.get().isLoaded("jei") || ModList.get().isLoaded("emi");
    }

    @Override
    protected void init() {
        description = Component.translatable("gui.wcwt.practice." + (classroom ? "room"
                : recipeViewer && PlusPresence.available() ? "welcome" : "welcome_basic"));
        textTop = Math.max(24, height / 2 - 75);
        int textWidth = Math.min(width - 24, 280);
        int buttons = textTop + font.split(description, textWidth).size() * 10 + 16;
        if (classroom) {
            addAction("resume", buttons, this::onClose);
            addAction("reset", buttons + 24, () -> request(WcwtPracticePacket.Action.RESET));
            addAction("exit", buttons + 48, () -> request(WcwtPracticePacket.Action.EXIT));
        } else {
            addAction("start", buttons, () -> request(WcwtPracticePacket.Action.START));
            addAction("reference", buttons + 24, () -> {
                onClose();
                reference.run();
            });
            addAction("later", buttons + 48, this::onClose);
        }
    }

    private void addAction(String key, int y, Runnable action) {
        addRenderableWidget(Button.builder(Component.translatable("gui.wcwt.practice." + key), b -> action.run())
                .bounds(width / 2 - 85, y, 170, 20).build());
    }

    private void request(WcwtPracticePacket.Action action) {
        onClose();
        PacketDistributor.sendToServer(new WcwtPracticePacket.Request(action, recipeViewer, "", ""));
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, title, width / 2, textTop - 17, 0xFFFFD67E);
        int y = textTop;
        for (var line : font.split(description, Math.min(width - 24, 280))) {
            graphics.drawCenteredString(font, line, width / 2, y, 0xFFE6E9F2);
            y += 10;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
