package com.lhy.wcwt.client.gui;

import com.lhy.wcwt.client.WcwtPracticeClient;
import com.lhy.wcwt.compat.plus.PlusPresence;
import com.lhy.wcwt.network.WcwtPracticePacket;
import com.lhy.wcwt.practice.WcwtPracticeChapter;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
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
    private boolean choosingChapter;

    public WcwtPracticeGuideScreen(Screen parent, Runnable reference) {
        super(Component.translatable("gui.wcwt.top_action.guide"));
        this.parent = parent;
        this.reference = reference;
        this.classroom = WcwtPracticeClient.inRoom();
        this.recipeViewer = ModList.get().isLoaded("jei") || ModList.get().isLoaded("emi");
    }

    @Override
    protected void init() {
        description = Component.translatable("gui.wcwt.practice." + (choosingChapter ? "choose_body" : classroom ? "room"
                : recipeViewer && PlusPresence.available() ? "welcome" : "welcome_basic"));
        int textWidth = Math.min(width - 24, 280);
        int textHeight = font.split(description, textWidth).size() * 10;
        int rows = choosingChapter ? WcwtPracticeChapter.values().length + 1 : 4;
        textTop = Math.max(22, (height - (textHeight + 24 * rows + 16)) / 2);
        int buttons = textTop + textHeight + 12;
        if (choosingChapter) {
            for (var chapter : WcwtPracticeChapter.values()) {
                var button = addAction(chapter.textKey(), buttons,
                        () -> request(classroom ? WcwtPracticePacket.Action.CHAPTER : WcwtPracticePacket.Action.START, chapter));
                button.active = chapter.isAvailable(recipeViewer && PlusPresence.available());
                if (!button.active) {
                    button.setTooltip(Tooltip.create(Component.translatable("message.wcwt.practice.chapter_requires_mods")));
                }
                buttons += 24;
            }
            addAction("gui.back", buttons, () -> showChapters(false));
        } else if (classroom) {
            addAction("resume", buttons, this::onClose);
            addAction("choose", buttons + 24, () -> showChapters(true));
            addAction("reset", buttons + 48, () -> request(WcwtPracticePacket.Action.RESET));
            addAction("exit", buttons + 72, () -> request(WcwtPracticePacket.Action.EXIT));
        } else {
            addAction("start", buttons, () -> request(WcwtPracticePacket.Action.START));
            addAction("choose", buttons + 24, () -> showChapters(true));
            addAction("reference", buttons + 48, () -> {
                onClose();
                reference.run();
            });
            addAction("later", buttons + 72, this::onClose);
        }
    }

    private Button addAction(String key, int y, Runnable action) {
        String translation = key.contains(".") ? key : "gui.wcwt.practice." + key;
        return addRenderableWidget(Button.builder(Component.translatable(translation), b -> action.run())
                .bounds(width / 2 - 85, y, 170, 20).build());
    }

    private void showChapters(boolean open) {
        choosingChapter = open;
        rebuildWidgets();
    }

    private void request(WcwtPracticePacket.Action action) {
        request(action, WcwtPracticeChapter.STORAGE);
    }

    private void request(WcwtPracticePacket.Action action, WcwtPracticeChapter chapter) {
        minecraft.setScreen(parent);
        PacketDistributor.sendToServer(new WcwtPracticePacket.Request(action, recipeViewer, "", "", chapter));
    }

    @Override
    public void onClose() {
        if (choosingChapter) {
            showChapters(false);
        } else {
            minecraft.setScreen(parent);
        }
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
