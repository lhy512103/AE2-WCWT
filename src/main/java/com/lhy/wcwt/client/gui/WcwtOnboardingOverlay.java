package com.lhy.wcwt.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * AE2 风格的终端交互式引导气泡：
 * 四周压暗并聚焦单个具体控件或区域，用简短的动作提示逐步引导操作。
 */
public final class WcwtOnboardingOverlay {
    public enum Step {
        COLLAPSE_TOGGLE("collapse_toggle"),
        TOP_FILTERS("top_filters"),
        MANUAL_MODES("manual_modes"),
        MANUAL_BULK_CRAFT("manual_bulk_craft"),
        PATTERN_ENCODE("pattern_encode"),
        PATTERN_ENCODE_BTN("pattern_encode_btn"),
        MANAGEMENT_BAR("management_bar"),
        MANAGEMENT_PROVIDERS("management_providers"),
        EAEP_CRAFTING_UPLOAD("eaep_crafting_upload"),
        EAEP_PROCESSING_UPLOAD("eaep_processing_upload"),
        EAEP_MAP_STEP1("eaep_map_step1"),
        EAEP_MAP_STEP2("eaep_map_step2"),
        EAEP_MAP_STEP3("eaep_map_step3"),
        EAEP_MAP_STEP4("eaep_map_step4"),
        DRIVE_PANEL("drive_panel"),
        EXTENDED_CARDS("extended_cards");

        private final String key;

        Step(String key) {
            this.key = key;
        }

        public String titleKey() {
            return "gui.wcwt.guide.step." + key + ".title";
        }

        public String bodyKey() {
            return "gui.wcwt.guide.step." + key + ".body";
        }

        public String shortKey() {
            return "gui.wcwt.guide.step." + key + ".short";
        }
    }

    public record TargetArea(@Nullable Rect2i spotlight, @Nullable Component statusHint) {
        public static TargetArea of(@Nullable Rect2i spotlight) {
            return new TargetArea(spotlight, null);
        }
    }

    @FunctionalInterface
    public interface TargetLocator {
        TargetArea locate(Step step);
    }

    private enum ArrowSide {
        NONE, LEFT, RIGHT, TOP, BOTTOM
    }

    private record CardPlacement(Rect2i rect, ArrowSide arrowSide) {
    }

    // AE2 原生灰白质感配色（无霓虹、无网页风）
    private static final int SCRIM_COLOR = 0x9E000000;
    private static final int FULL_SCRIM_COLOR = 0x8C000000;
    private static final int OUTER_BORDER = 0xFF2B2E3B;
    private static final int PANEL_BG = 0xFFD2D4DC;
    private static final int HEADER_BG = 0xFFC0C3CE;
    private static final int PANEL_HI = 0xFFF4F5F8;
    private static final int PANEL_LO = 0xFF8B8F9E;
    private static final int DIVIDER = 0xFF9EA2B0;

    private static final int HINT_BG = 0xFFEAE2C8;
    private static final int HINT_BORDER = 0xFFB09B64;
    private static final int HINT_TEXT = 0xFF5A4518;

    private static final int BTN_BG = 0xFFC2C6D2;
    private static final int BTN_HOVER = 0xFFDCE6F4;
    private static final int BTN_PRIMARY = 0xFFADB8D0;
    private static final int BTN_PRIMARY_HOVER = 0xFFC6D6F0;
    private static final int BTN_DISABLED = 0xFFC8CAD2;

    private static final int TEXT_DARK = 0xFF2B2E3B;
    private static final int TEXT_BODY = 0xFF333745;
    private static final int TEXT_MUTED = 0xFF6B7080;

    private static final int CARD_WIDTH = 214;
    private static final int CARD_MAX_HEIGHT = 188;
    private static final int HEADER_HEIGHT = 20;
    private static final int FOOTER_HEIGHT = 22;
    private static final int PAD_X = 8;
    private static final int PAD_Y = 5;
    private static final int LINE_H = 10;
    private static final int INDEX_ROW_H = 13;
    private static final int SPOT_GAP = 8;

    private final TargetLocator locator;
    private boolean active;
    private int stepIndex;
    private boolean showingIndex;
    private int bodyScroll;
    private int maxBodyScroll;
    private int indexScroll;
    private int maxIndexScroll;

    private Rect2i cardRect = new Rect2i(0, 0, 0, 0);
    private Rect2i bodyRect = new Rect2i(0, 0, 0, 0);
    private Rect2i prevBtnRect = new Rect2i(0, 0, 0, 0);
    private Rect2i nextBtnRect = new Rect2i(0, 0, 0, 0);
    private Rect2i indexBtnRect = new Rect2i(0, 0, 0, 0);
    private Rect2i closeBtnRect = new Rect2i(0, 0, 0, 0);
    private final List<Rect2i> indexRowRects = new ArrayList<>();

    public WcwtOnboardingOverlay(TargetLocator locator) {
        this.locator = locator;
    }

    public boolean isActive() {
        return active;
    }

    public void open() {
        this.active = true;
        this.showingIndex = false;
        this.bodyScroll = 0;
        this.indexScroll = 0;
        playClick();
    }

    public void close() {
        this.active = false;
        this.showingIndex = false;
    }

    public void render(GuiGraphics guiGraphics, Font font, int screenW, int screenH, int mouseX, int mouseY) {
        if (!active) {
            return;
        }
        Step[] steps = Step.values();
        stepIndex = Mth.clamp(stepIndex, 0, steps.length - 1);
        Step step = steps[stepIndex];
        TargetArea area = locator.locate(step);
        Rect2i spotlight = clampSpotlight(area.spotlight(), screenW, screenH);

        var pose = guiGraphics.pose();
        pose.pushPose();
        pose.translate(0, 0, 600.0F);

        renderBackdrop(guiGraphics, spotlight, screenW, screenH);
        if (spotlight != null) {
            renderSpotlightFrame(guiGraphics, spotlight);
        }

        int cardW = Math.min(CARD_WIDTH, Math.max(168, screenW - 16));
        int textWidth = cardW - PAD_X * 2 - 4;

        List<FormattedCharSequence> hintLines = area.statusHint() != null
                ? font.split(area.statusHint(), textWidth - 4)
                : List.of();
        int hintBlockH = hintLines.isEmpty() ? 0 : hintLines.size() * LINE_H + 7;

        List<FormattedCharSequence> bodyLines = buildWrappedBody(font, Component.translatable(step.bodyKey()), textWidth);
        int contentHeight = showingIndex
                ? steps.length * INDEX_ROW_H + 2
                : bodyLines.size() * LINE_H + 2;

        int maxCardH = Math.min(CARD_MAX_HEIGHT, Math.max(88, screenH - 16));
        int desiredH = HEADER_HEIGHT + FOOTER_HEIGHT + PAD_Y * 2 + hintBlockH + contentHeight;
        int cardH = Mth.clamp(desiredH, 74, maxCardH);

        CardPlacement placement = placeCard(spotlight, cardW, cardH, screenW, screenH);
        cardRect = placement.rect();
        renderCard(guiGraphics, font, step, steps, spotlight, placement.arrowSide(),
                hintLines, hintBlockH, bodyLines, contentHeight, mouseX, mouseY);

        pose.popPose();
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!active) {
            return false;
        }
        if (button != 0) {
            return true;
        }
        int mx = (int) Math.round(mouseX);
        int my = (int) Math.round(mouseY);

        if (contains(closeBtnRect, mx, my)) {
            playClick();
            close();
            return true;
        }
        if (contains(indexBtnRect, mx, my)) {
            playClick();
            showingIndex = !showingIndex;
            indexScroll = 0;
            return true;
        }
        if (contains(prevBtnRect, mx, my)) {
            if (stepIndex > 0) {
                playClick();
                goToStep(stepIndex - 1);
            }
            return true;
        }
        if (contains(nextBtnRect, mx, my)) {
            playClick();
            if (stepIndex + 1 < Step.values().length) {
                goToStep(stepIndex + 1);
            } else {
                close();
            }
            return true;
        }
        if (showingIndex && contains(bodyRect, mx, my)) {
            for (int i = 0; i < indexRowRects.size(); i++) {
                if (contains(indexRowRects.get(i), mx, my)) {
                    playClick();
                    goToStep(i);
                    return true;
                }
            }
        }
        return true;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        if (!active) {
            return false;
        }
        int delta = scrollY > 0 ? -14 : 14;
        if (showingIndex) {
            indexScroll = Mth.clamp(indexScroll + delta, 0, maxIndexScroll);
        } else {
            bodyScroll = Mth.clamp(bodyScroll + delta, 0, maxBodyScroll);
        }
        return true;
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!active) {
            return false;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            playClick();
            if (showingIndex) {
                showingIndex = false;
            } else {
                close();
            }
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_A || keyCode == GLFW.GLFW_KEY_PAGE_UP) {
            if (stepIndex > 0) {
                playClick();
                goToStep(stepIndex - 1);
            }
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT || keyCode == GLFW.GLFW_KEY_D
                || keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER
                || keyCode == GLFW.GLFW_KEY_SPACE || keyCode == GLFW.GLFW_KEY_PAGE_DOWN) {
            playClick();
            if (stepIndex + 1 < Step.values().length) {
                goToStep(stepIndex + 1);
            } else {
                close();
            }
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_UP) {
            if (showingIndex) {
                indexScroll = Mth.clamp(indexScroll - 14, 0, maxIndexScroll);
            } else {
                bodyScroll = Mth.clamp(bodyScroll - 14, 0, maxBodyScroll);
            }
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_DOWN) {
            if (showingIndex) {
                indexScroll = Mth.clamp(indexScroll + 14, 0, maxIndexScroll);
            } else {
                bodyScroll = Mth.clamp(bodyScroll + 14, 0, maxBodyScroll);
            }
            return true;
        }
        return true;
    }

    public boolean charTyped(char codePoint, int modifiers) {
        return active;
    }

    private void goToStep(int index) {
        this.stepIndex = Mth.clamp(index, 0, Step.values().length - 1);
        this.showingIndex = false;
        this.bodyScroll = 0;
    }

    private void renderBackdrop(GuiGraphics guiGraphics, @Nullable Rect2i spotlight, int screenW, int screenH) {
        if (spotlight == null) {
            guiGraphics.fill(0, 0, screenW, screenH, FULL_SCRIM_COLOR);
            return;
        }
        int sx0 = spotlight.getX();
        int sy0 = spotlight.getY();
        int sx1 = sx0 + spotlight.getWidth();
        int sy1 = sy0 + spotlight.getHeight();
        if (sy0 > 0) {
            guiGraphics.fill(0, 0, screenW, sy0, SCRIM_COLOR);
        }
        if (sy1 < screenH) {
            guiGraphics.fill(0, sy1, screenW, screenH, SCRIM_COLOR);
        }
        if (sx0 > 0) {
            guiGraphics.fill(0, sy0, sx0, sy1, SCRIM_COLOR);
        }
        if (sx1 < screenW) {
            guiGraphics.fill(sx1, sy0, screenW, sy1, SCRIM_COLOR);
        }
    }

    private void renderSpotlightFrame(GuiGraphics guiGraphics, Rect2i spotlight) {
        int x0 = spotlight.getX();
        int y0 = spotlight.getY();
        int x1 = x0 + spotlight.getWidth();
        int y1 = y0 + spotlight.getHeight();
        // 干净的 AE 风格白色聚焦边框，无霓虹杂色
        drawBorder(guiGraphics, x0 - 2, y0 - 2, x1 + 2, y1 + 2, 0x55FFFFFF);
        drawBorder(guiGraphics, x0 - 1, y0 - 1, x1 + 1, y1 + 1, 0xFFFFFFFF);
    }

    private void renderCard(GuiGraphics guiGraphics, Font font, Step step, Step[] steps,
                            @Nullable Rect2i spotlight, ArrowSide arrowSide,
                            List<FormattedCharSequence> hintLines, int hintBlockH,
                            List<FormattedCharSequence> bodyLines, int contentHeight,
                            int mouseX, int mouseY) {
        int x = cardRect.getX();
        int y = cardRect.getY();
        int w = cardRect.getWidth();
        int h = cardRect.getHeight();

        // 投影 + AE2 立体浮雕底板
        guiGraphics.fill(x + 2, y + 2, x + w + 2, y + h + 2, 0x55000000);
        drawBevelPanel(guiGraphics, x, y, w, h, PANEL_BG);

        // 顶部标题条
        guiGraphics.fill(x + 2, y + 2, x + w - 2, y + HEADER_HEIGHT, HEADER_BG);
        guiGraphics.fill(x + 2, y + HEADER_HEIGHT, x + w - 2, y + HEADER_HEIGHT + 1, DIVIDER);

        closeBtnRect = new Rect2i(x + w - 16, y + 4, 12, 12);
        Component indexLabel = Component.translatable(showingIndex
                ? "gui.wcwt.guide.back_to_step" : "gui.wcwt.guide.index");
        int indexBtnW = Math.max(24, font.width(indexLabel) + 8);
        indexBtnRect = new Rect2i(closeBtnRect.getX() - indexBtnW - 3, y + 4, indexBtnW, 12);

        drawAeButton(guiGraphics, font, indexBtnRect, indexLabel,
                showingIndex, true, contains(indexBtnRect, mouseX, mouseY));
        drawAeButton(guiGraphics, font, closeBtnRect, Component.literal("×"),
                false, true, contains(closeBtnRect, mouseX, mouseY));

        int titleX = x + 7;
        int titleMaxW = Math.max(24, indexBtnRect.getX() - titleX - 4);
        Component headerTitle = showingIndex
                ? Component.translatable("gui.wcwt.guide.index_title")
                : Component.translatable(step.titleKey());
        String clippedTitle = font.plainSubstrByWidth(headerTitle.getString(), titleMaxW);
        guiGraphics.drawString(font, clippedTitle, titleX, y + 7, TEXT_DARK, false);

        // 指向高亮区域的像素小三角
        if (spotlight != null && arrowSide != ArrowSide.NONE) {
            renderArrow(guiGraphics, spotlight, arrowSide);
        }

        // 可选状态提示条
        int contentTop = y + HEADER_HEIGHT + PAD_Y;
        if (!showingIndex && !hintLines.isEmpty()) {
            int hx0 = x + PAD_X;
            int hx1 = x + w - PAD_X;
            int hy0 = contentTop - 1;
            int hy1 = hy0 + hintBlockH - 2;
            guiGraphics.fill(hx0, hy0, hx1, hy1, HINT_BG);
            drawBorder(guiGraphics, hx0, hy0, hx1, hy1, HINT_BORDER);
            int ly = hy0 + 3;
            for (FormattedCharSequence line : hintLines) {
                guiGraphics.drawString(font, line, hx0 + 4, ly, HINT_TEXT, false);
                ly += LINE_H;
            }
            contentTop += hintBlockH;
        }

        int contentBottom = y + h - FOOTER_HEIGHT - PAD_Y;
        int visibleH = Math.max(16, contentBottom - contentTop);
        bodyRect = new Rect2i(x + PAD_X, contentTop, w - PAD_X * 2, visibleH);

        guiGraphics.enableScissor(bodyRect.getX(), bodyRect.getY(),
                bodyRect.getX() + bodyRect.getWidth(), bodyRect.getY() + bodyRect.getHeight());
        indexRowRects.clear();
        if (showingIndex) {
            maxIndexScroll = Math.max(0, contentHeight - visibleH);
            indexScroll = Mth.clamp(indexScroll, 0, maxIndexScroll);
            int rowW = bodyRect.getWidth() - (maxIndexScroll > 0 ? 5 : 0);
            for (int i = 0; i < steps.length; i++) {
                int ry = bodyRect.getY() + i * INDEX_ROW_H - indexScroll;
                Rect2i rowRect = new Rect2i(bodyRect.getX(), ry, rowW, INDEX_ROW_H - 1);
                indexRowRects.add(rowRect);
                boolean selected = i == stepIndex;
                boolean hovered = contains(bodyRect, mouseX, mouseY) && contains(rowRect, mouseX, mouseY);
                if (selected) {
                    guiGraphics.fill(rowRect.getX(), rowRect.getY(),
                            rowRect.getX() + rowRect.getWidth(), rowRect.getY() + rowRect.getHeight(), 0xFFB8C8E0);
                } else if (hovered) {
                    guiGraphics.fill(rowRect.getX(), rowRect.getY(),
                            rowRect.getX() + rowRect.getWidth(), rowRect.getY() + rowRect.getHeight(), 0xFFC5C9D4);
                }
                String label = (i + 1) + ". " + Component.translatable(steps[i].shortKey()).getString();
                String clipped = font.plainSubstrByWidth(label, rowW - 6);
                guiGraphics.drawString(font, clipped, rowRect.getX() + 3, rowRect.getY() + 2,
                        selected ? 0xFF1A2540 : TEXT_BODY, false);
            }
        } else {
            maxBodyScroll = Math.max(0, contentHeight - visibleH);
            bodyScroll = Mth.clamp(bodyScroll, 0, maxBodyScroll);
            int ly = bodyRect.getY() - bodyScroll;
            for (FormattedCharSequence line : bodyLines) {
                if (ly + LINE_H >= bodyRect.getY() && ly <= bodyRect.getY() + bodyRect.getHeight()) {
                    guiGraphics.drawString(font, line, bodyRect.getX(), ly, TEXT_BODY, false);
                }
                ly += LINE_H;
            }
        }
        guiGraphics.disableScissor();

        int activeMaxScroll = showingIndex ? maxIndexScroll : maxBodyScroll;
        int activeScroll = showingIndex ? indexScroll : bodyScroll;
        if (activeMaxScroll > 0) {
            int trackX = bodyRect.getX() + bodyRect.getWidth() - 3;
            int trackY = bodyRect.getY();
            int trackH = bodyRect.getHeight();
            guiGraphics.fill(trackX, trackY, trackX + 3, trackY + trackH, 0xFFB4B8C4);
            int thumbH = Math.max(12, Math.round((float) trackH * trackH / (trackH + activeMaxScroll)));
            int thumbY = trackY + Math.round((float) (trackH - thumbH) * activeScroll / activeMaxScroll);
            guiGraphics.fill(trackX, thumbY, trackX + 3, thumbY + thumbH, 0xFF666C7E);
        }

        // 底部分隔线 + 简洁页码与翻页按钮
        int footerY = y + h - FOOTER_HEIGHT;
        guiGraphics.fill(x + 2, footerY, x + w - 2, footerY + 1, DIVIDER);

        Component prevLabel = Component.translatable("gui.wcwt.guide.prev");
        Component nextLabel = Component.translatable(stepIndex + 1 < steps.length
                ? "gui.wcwt.guide.next" : "gui.wcwt.guide.done");
        int prevW = Math.max(38, font.width(prevLabel) + 10);
        int nextW = Math.max(38, font.width(nextLabel) + 10);
        int btnY = footerY + 4;
        prevBtnRect = new Rect2i(x + 6, btnY, prevW, 14);
        nextBtnRect = new Rect2i(x + w - nextW - 6, btnY, nextW, 14);

        boolean canPrev = stepIndex > 0;
        drawAeButton(guiGraphics, font, prevBtnRect, prevLabel, false, canPrev,
                canPrev && contains(prevBtnRect, mouseX, mouseY));
        drawAeButton(guiGraphics, font, nextBtnRect, nextLabel, true, true,
                contains(nextBtnRect, mouseX, mouseY));

        String page = (stepIndex + 1) + " / " + steps.length;
        int pageX = x + (w - font.width(page)) / 2;
        guiGraphics.drawString(font, page, pageX, footerY + 7, TEXT_MUTED, false);
    }

    private void renderArrow(GuiGraphics guiGraphics, Rect2i spotlight, ArrowSide side) {
        int cx = Mth.clamp(spotlight.getX() + spotlight.getWidth() / 2,
                cardRect.getX() + 10, cardRect.getX() + cardRect.getWidth() - 10);
        int cy = Mth.clamp(spotlight.getY() + spotlight.getHeight() / 2,
                cardRect.getY() + HEADER_HEIGHT + 6, cardRect.getY() + cardRect.getHeight() - FOOTER_HEIGHT - 6);
        int x0 = cardRect.getX();
        int y0 = cardRect.getY();
        int x1 = x0 + cardRect.getWidth();
        int y1 = y0 + cardRect.getHeight();
        switch (side) {
            case LEFT -> {
                for (int i = 0; i < 4; i++) {
                    guiGraphics.fill(x0 - 4 + i, cy - i, x0 - 3 + i, cy + i + 1, i == 0 ? OUTER_BORDER : PANEL_BG);
                }
            }
            case RIGHT -> {
                for (int i = 0; i < 4; i++) {
                    guiGraphics.fill(x1 + 3 - i, cy - i, x1 + 4 - i, cy + i + 1, i == 0 ? OUTER_BORDER : PANEL_BG);
                }
            }
            case TOP -> {
                for (int i = 0; i < 4; i++) {
                    guiGraphics.fill(cx - i, y0 - 4 + i, cx + i + 1, y0 - 3 + i, i == 0 ? OUTER_BORDER : HEADER_BG);
                }
            }
            case BOTTOM -> {
                for (int i = 0; i < 4; i++) {
                    guiGraphics.fill(cx - i, y1 + 3 - i, cx + i + 1, y1 + 4 - i, i == 0 ? OUTER_BORDER : PANEL_BG);
                }
            }
            case NONE -> {
            }
        }
    }

    private static void drawBevelPanel(GuiGraphics guiGraphics, int x, int y, int w, int h, int fill) {
        guiGraphics.fill(x, y, x + w, y + h, OUTER_BORDER);
        guiGraphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
        // 顶部/左侧亮边
        guiGraphics.fill(x + 1, y + 1, x + w - 2, y + 2, PANEL_HI);
        guiGraphics.fill(x + 1, y + 1, x + 2, y + h - 2, PANEL_HI);
        // 底部/右侧暗边
        guiGraphics.fill(x + 2, y + h - 2, x + w - 1, y + h - 1, PANEL_LO);
        guiGraphics.fill(x + w - 2, y + 2, x + w - 1, y + h - 1, PANEL_LO);
    }

    private static void drawAeButton(GuiGraphics guiGraphics, Font font, Rect2i rect, Component label,
                                     boolean primary, boolean enabled, boolean hovered) {
        int x = rect.getX();
        int y = rect.getY();
        int w = rect.getWidth();
        int h = rect.getHeight();
        int bg = !enabled ? BTN_DISABLED
                : primary ? (hovered ? BTN_PRIMARY_HOVER : BTN_PRIMARY)
                : (hovered ? BTN_HOVER : BTN_BG);
        drawBevelPanel(guiGraphics, x, y, w, h, bg);
        int textColor = !enabled ? TEXT_MUTED : TEXT_DARK;
        int tx = x + (w - font.width(label)) / 2;
        int ty = y + (h - font.lineHeight) / 2 + 1;
        guiGraphics.drawString(font, label, tx, ty, textColor, false);
    }

    private static List<FormattedCharSequence> buildWrappedBody(Font font, Component text, int maxWidth) {
        String raw = text.getString();
        String[] paragraphs = raw.split("\n", -1);
        List<FormattedCharSequence> lines = new ArrayList<>();
        for (String paragraph : paragraphs) {
            if (paragraph.isEmpty()) {
                lines.add(FormattedCharSequence.EMPTY);
            } else {
                lines.addAll(font.split(Component.literal(paragraph), Math.max(60, maxWidth)));
            }
        }
        return lines;
    }

    private static CardPlacement placeCard(@Nullable Rect2i spotlight, int cardW, int cardH, int screenW, int screenH) {
        int pad = 8;
        if (spotlight == null) {
            return new CardPlacement(new Rect2i((screenW - cardW) / 2, (screenH - cardH) / 2, cardW, cardH),
                    ArrowSide.NONE);
        }
        int sx0 = spotlight.getX();
        int sy0 = spotlight.getY();
        int sx1 = sx0 + spotlight.getWidth();
        int sy1 = sy0 + spotlight.getHeight();
        int centerY = Mth.clamp(sy0 + (spotlight.getHeight() - cardH) / 2, pad, Math.max(pad, screenH - cardH - pad));
        int centerX = Mth.clamp(sx0 + (spotlight.getWidth() - cardW) / 2, pad, Math.max(pad, screenW - cardW - pad));

        // 优先放在屏幕中段方向（若焦点偏右则优先放左侧，偏左则优先放右侧），尽量不碰 JEI 边缘
        boolean preferLeft = (sx0 + sx1) > screenW;
        if (preferLeft) {
            if (sx0 - SPOT_GAP - cardW >= pad) {
                return new CardPlacement(new Rect2i(sx0 - SPOT_GAP - cardW, centerY, cardW, cardH), ArrowSide.RIGHT);
            }
            if (sx1 + SPOT_GAP + cardW <= screenW - pad) {
                return new CardPlacement(new Rect2i(sx1 + SPOT_GAP, centerY, cardW, cardH), ArrowSide.LEFT);
            }
        } else {
            if (sx1 + SPOT_GAP + cardW <= screenW - pad) {
                return new CardPlacement(new Rect2i(sx1 + SPOT_GAP, centerY, cardW, cardH), ArrowSide.LEFT);
            }
            if (sx0 - SPOT_GAP - cardW >= pad) {
                return new CardPlacement(new Rect2i(sx0 - SPOT_GAP - cardW, centerY, cardW, cardH), ArrowSide.RIGHT);
            }
        }
        if (sy0 - SPOT_GAP - cardH >= pad) {
            return new CardPlacement(new Rect2i(centerX, sy0 - SPOT_GAP - cardH, cardW, cardH), ArrowSide.BOTTOM);
        }
        if (sy1 + SPOT_GAP + cardH <= screenH - pad) {
            return new CardPlacement(new Rect2i(centerX, sy1 + SPOT_GAP, cardW, cardH), ArrowSide.TOP);
        }
        int x = Mth.clamp(preferLeft ? pad : screenW - cardW - pad, pad, Math.max(pad, screenW - cardW - pad));
        int y = Mth.clamp(centerY, pad, Math.max(pad, screenH - cardH - pad));
        return new CardPlacement(new Rect2i(x, y, cardW, cardH), ArrowSide.NONE);
    }

    @Nullable
    private static Rect2i clampSpotlight(@Nullable Rect2i rect, int screenW, int screenH) {
        if (rect == null || rect.getWidth() <= 0 || rect.getHeight() <= 0) {
            return null;
        }
        int x0 = Mth.clamp(rect.getX(), 2, Math.max(2, screenW - 2));
        int y0 = Mth.clamp(rect.getY(), 2, Math.max(2, screenH - 2));
        int x1 = Mth.clamp(rect.getX() + rect.getWidth(), x0 + 1, screenW - 2);
        int y1 = Mth.clamp(rect.getY() + rect.getHeight(), y0 + 1, screenH - 2);
        return new Rect2i(x0, y0, Math.max(1, x1 - x0), Math.max(1, y1 - y0));
    }

    private static void drawBorder(GuiGraphics guiGraphics, int x0, int y0, int x1, int y1, int color) {
        guiGraphics.fill(x0, y0, x1, y0 + 1, color);
        guiGraphics.fill(x0, y1 - 1, x1, y1, color);
        guiGraphics.fill(x0, y0, x0 + 1, y1, color);
        guiGraphics.fill(x1 - 1, y0, x1, y1, color);
    }

    private static boolean contains(Rect2i rect, int x, int y) {
        return x >= rect.getX() && x < rect.getX() + rect.getWidth()
                && y >= rect.getY() && y < rect.getY() + rect.getHeight();
    }

    private static void playClick() {
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }
}
