package com.lhy.wcwt.client.gui;

import net.minecraft.Util;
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
 * 终端交互式聚光灯新手指南覆盖层：
 * 屏幕四周压暗，高亮聚焦当前讲解的终端区域，并在不遮挡焦点的位置显示结构化步骤说明与快速目录。
 */
public final class WcwtOnboardingOverlay {
    public enum Step {
        OVERVIEW("overview"),
        TOP_AND_STORAGE("top_and_storage"),
        MANUAL_WORKSPACE("manual_workspace"),
        PATTERN_ENCODING("pattern_encoding"),
        EXPANDED_CACHE_BATCH("expanded_cache_batch"),
        PATTERN_MANAGEMENT_OVERVIEW("pattern_management_overview"),
        EAEP_UPLOAD_AND_UNIQUE("eaep_upload_and_unique"),
        EAEP_MAPPING_GUIDE("eaep_mapping_guide"),
        EXTENDED_BAR_AND_UPGRADES("extended_bar_and_upgrades"),
        DRIVE_AND_WORKBENCH("drive_and_workbench"),
        TOOLKIT_AND_EXTRABAR("toolkit_and_extrabar"),
        ADVANCED_CODING_AND_TIPS("advanced_coding_and_tips");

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

    private static final int SCRIM_COLOR = 0xB8090D16;
    private static final int FULL_SCRIM_COLOR = 0x98090D16;
    private static final int CARD_BG = 0xF5171C28;
    private static final int CARD_HEADER_BG = 0xFF1F2738;
    private static final int CARD_FOOTER_BG = 0xFF1B2231;
    private static final int CARD_BORDER = 0xFF475569;
    private static final int ACCENT_CYAN = 0xFF38BDF8;
    private static final int ACCENT_GOLD = 0xFFFACC15;
    private static final int HINT_BG = 0x33F59E0B;
    private static final int HINT_BORDER = 0xAAF59E0B;
    private static final int BTN_BG = 0xFF283347;
    private static final int BTN_BG_HOVER = 0xFF354560;
    private static final int BTN_BG_PRIMARY = 0xFF0284C7;
    private static final int BTN_BG_PRIMARY_HOVER = 0xFF0EA5E9;
    private static final int BTN_BG_DISABLED = 0xFF1E2433;
    private static final int TEXT_PRIMARY = 0xFFF1F5F9;
    private static final int TEXT_SECONDARY = 0xFFCBD5E1;
    private static final int TEXT_MUTED = 0xFF64748B;

    private static final int CARD_MAX_WIDTH = 276;
    private static final int CARD_MAX_HEIGHT = 236;
    private static final int HEADER_HEIGHT = 24;
    private static final int FOOTER_HEIGHT = 24;
    private static final int BODY_PAD_X = 9;
    private static final int BODY_PAD_Y = 6;
    private static final int LINE_HEIGHT = 10;
    private static final int INDEX_ROW_HEIGHT = 15;
    private static final int SPOTLIGHT_MARGIN = 10;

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
        pose.translate(0, 0, 500.0F);

        renderBackdrop(guiGraphics, spotlight, screenW, screenH);
        if (spotlight != null) {
            renderSpotlightFrame(guiGraphics, spotlight);
        }

        int cardW = Math.min(CARD_MAX_WIDTH, Math.max(180, screenW - 16));
        int textWidth = cardW - BODY_PAD_X * 2 - 6;

        List<FormattedCharSequence> hintLines = area.statusHint() != null
                ? font.split(area.statusHint(), textWidth - 6)
                : List.of();
        int hintBlockH = hintLines.isEmpty() ? 0 : hintLines.size() * LINE_HEIGHT + 8;

        List<FormattedCharSequence> bodyLines = buildWrappedBody(font, Component.translatable(step.bodyKey()), textWidth);
        int contentHeight = showingIndex
                ? steps.length * INDEX_ROW_HEIGHT + 4
                : bodyLines.size() * LINE_HEIGHT + 4;

        int maxCardH = Math.min(CARD_MAX_HEIGHT, Math.max(120, screenH - 16));
        int desiredH = HEADER_HEIGHT + FOOTER_HEIGHT + BODY_PAD_Y * 2 + hintBlockH + contentHeight;
        int cardH = Mth.clamp(desiredH, 108, maxCardH);

        cardRect = placeCard(spotlight, cardW, cardH, screenW, screenH);
        renderCard(guiGraphics, font, step, steps, hintLines, hintBlockH, bodyLines, contentHeight, mouseX, mouseY);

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
        int delta = scrollY > 0 ? -16 : 16;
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
                indexScroll = Mth.clamp(indexScroll - 16, 0, maxIndexScroll);
            } else {
                bodyScroll = Mth.clamp(bodyScroll - 16, 0, maxBodyScroll);
            }
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_DOWN) {
            if (showingIndex) {
                indexScroll = Mth.clamp(indexScroll + 16, 0, maxIndexScroll);
            } else {
                bodyScroll = Mth.clamp(bodyScroll + 16, 0, maxBodyScroll);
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

        float pulse = 0.55F + 0.45F * Mth.sin((float) (Util.getMillis() % 1800L) / 1800.0F * Mth.TWO_PI);
        int haloAlpha = Mth.clamp((int) (pulse * 170.0F), 50, 190);
        int haloColor = (haloAlpha << 24) | 0x38BDF8;

        drawBorder(guiGraphics, x0 - 2, y0 - 2, x1 + 2, y1 + 2, haloColor);
        drawBorder(guiGraphics, x0 - 1, y0 - 1, x1 + 1, y1 + 1, ACCENT_CYAN);

        int corner = Math.min(6, Math.min(spotlight.getWidth() / 3, spotlight.getHeight() / 3));
        if (corner >= 3) {
            // 四个金色角标，让高亮区在浅色/深色主题下都一眼可见
            guiGraphics.fill(x0 - 2, y0 - 2, x0 - 2 + corner, y0 - 1, ACCENT_GOLD);
            guiGraphics.fill(x0 - 2, y0 - 2, x0 - 1, y0 - 2 + corner, ACCENT_GOLD);

            guiGraphics.fill(x1 + 2 - corner, y0 - 2, x1 + 2, y0 - 1, ACCENT_GOLD);
            guiGraphics.fill(x1 + 1, y0 - 2, x1 + 2, y0 - 2 + corner, ACCENT_GOLD);

            guiGraphics.fill(x0 - 2, y1 + 1, x0 - 2 + corner, y1 + 2, ACCENT_GOLD);
            guiGraphics.fill(x0 - 2, y1 + 2 - corner, x0 - 1, y1 + 2, ACCENT_GOLD);

            guiGraphics.fill(x1 + 2 - corner, y1 + 1, x1 + 2, y1 + 2, ACCENT_GOLD);
            guiGraphics.fill(x1 + 1, y1 + 2 - corner, x1 + 2, y1 + 2, ACCENT_GOLD);
        }
    }

    private void renderCard(GuiGraphics guiGraphics, Font font, Step step, Step[] steps,
                            List<FormattedCharSequence> hintLines, int hintBlockH,
                            List<FormattedCharSequence> bodyLines, int contentHeight,
                            int mouseX, int mouseY) {
        int x = cardRect.getX();
        int y = cardRect.getY();
        int w = cardRect.getWidth();
        int h = cardRect.getHeight();

        // 投影与主底板
        guiGraphics.fill(x + 3, y + 3, x + w + 3, y + h + 3, 0x66000000);
        guiGraphics.fill(x, y, x + w, y + h, CARD_BG);
        guiGraphics.fill(x, y, x + w, y + HEADER_HEIGHT, CARD_HEADER_BG);
        guiGraphics.fill(x, y + h - FOOTER_HEIGHT, x + w, y + h, CARD_FOOTER_BG);
        guiGraphics.fill(x, y, x + w, y + 2, ACCENT_CYAN);
        drawBorder(guiGraphics, x, y, x + w, y + h, CARD_BORDER);
        guiGraphics.fill(x + 1, y + HEADER_HEIGHT, x + w - 1, y + HEADER_HEIGHT + 1, 0xFF2D3748);
        guiGraphics.fill(x + 1, y + h - FOOTER_HEIGHT, x + w - 1, y + h - FOOTER_HEIGHT + 1, 0xFF2D3748);

        // 标题栏：步骤编号胶囊 + 标题 + 目录按钮 + 关闭按钮
        String badge = (stepIndex + 1) + "/" + steps.length;
        int badgeW = font.width(badge) + 8;
        int badgeX = x + 7;
        int badgeY = y + 6;
        guiGraphics.fill(badgeX, badgeY, badgeX + badgeW, badgeY + 12, 0xFF0C4A6E);
        drawBorder(guiGraphics, badgeX, badgeY, badgeX + badgeW, badgeY + 12, ACCENT_CYAN);
        guiGraphics.drawString(font, badge, badgeX + 4, badgeY + 2, 0xFFE0F2FE, false);

        closeBtnRect = new Rect2i(x + w - 19, y + 5, 14, 14);
        Component indexLabel = Component.translatable(showingIndex
                ? "gui.wcwt.guide.back_to_step" : "gui.wcwt.guide.index");
        int indexBtnW = Math.max(28, font.width(indexLabel) + 10);
        indexBtnRect = new Rect2i(closeBtnRect.getX() - indexBtnW - 4, y + 5, indexBtnW, 14);

        drawPillButton(guiGraphics, font, indexBtnRect, indexLabel,
                showingIndex, true, contains(indexBtnRect, mouseX, mouseY));
        drawPillButton(guiGraphics, font, closeBtnRect, Component.literal("×"),
                false, true, contains(closeBtnRect, mouseX, mouseY));

        int titleX = badgeX + badgeW + 6;
        int titleMaxW = Math.max(24, indexBtnRect.getX() - titleX - 4);
        Component headerTitle = showingIndex
                ? Component.translatable("gui.wcwt.guide.index_title")
                : Component.translatable(step.titleKey());
        String clippedTitle = font.plainSubstrByWidth(headerTitle.getString(), titleMaxW);
        guiGraphics.drawString(font, clippedTitle, titleX, y + 8, TEXT_PRIMARY, true);

        // 可选状态提示条（例如当前处于折叠模式或未打开某扩展面板）
        int contentTop = y + HEADER_HEIGHT + BODY_PAD_Y;
        if (!showingIndex && !hintLines.isEmpty()) {
            int hx0 = x + BODY_PAD_X;
            int hx1 = x + w - BODY_PAD_X;
            int hy0 = contentTop - 2;
            int hy1 = hy0 + hintBlockH - 2;
            guiGraphics.fill(hx0, hy0, hx1, hy1, HINT_BG);
            drawBorder(guiGraphics, hx0, hy0, hx1, hy1, HINT_BORDER);
            int ly = hy0 + 3;
            for (FormattedCharSequence line : hintLines) {
                guiGraphics.drawString(font, line, hx0 + 4, ly, 0xFFFDE68A, false);
                ly += LINE_HEIGHT;
            }
            contentTop += hintBlockH;
        }

        int contentBottom = y + h - FOOTER_HEIGHT - BODY_PAD_Y;
        int visibleH = Math.max(20, contentBottom - contentTop);
        bodyRect = new Rect2i(x + BODY_PAD_X, contentTop, w - BODY_PAD_X * 2, visibleH);

        // 主体内容或目录列表（带裁剪和滚动条）
        guiGraphics.enableScissor(bodyRect.getX(), bodyRect.getY(),
                bodyRect.getX() + bodyRect.getWidth(), bodyRect.getY() + bodyRect.getHeight());
        indexRowRects.clear();
        if (showingIndex) {
            maxIndexScroll = Math.max(0, contentHeight - visibleH);
            indexScroll = Mth.clamp(indexScroll, 0, maxIndexScroll);
            int rowW = bodyRect.getWidth() - (maxIndexScroll > 0 ? 6 : 0);
            for (int i = 0; i < steps.length; i++) {
                int ry = bodyRect.getY() + 1 + i * INDEX_ROW_HEIGHT - indexScroll;
                Rect2i rowRect = new Rect2i(bodyRect.getX(), ry, rowW, INDEX_ROW_HEIGHT - 1);
                indexRowRects.add(rowRect);
                boolean selected = i == stepIndex;
                boolean hovered = contains(bodyRect, mouseX, mouseY) && contains(rowRect, mouseX, mouseY);
                if (selected) {
                    guiGraphics.fill(rowRect.getX(), rowRect.getY(),
                            rowRect.getX() + rowRect.getWidth(), rowRect.getY() + rowRect.getHeight(), 0x4438BDF8);
                    guiGraphics.fill(rowRect.getX(), rowRect.getY(),
                            rowRect.getX() + 2, rowRect.getY() + rowRect.getHeight(), ACCENT_CYAN);
                } else if (hovered) {
                    guiGraphics.fill(rowRect.getX(), rowRect.getY(),
                            rowRect.getX() + rowRect.getWidth(), rowRect.getY() + rowRect.getHeight(), 0x3364748B);
                }
                String prefix = String.format("%02d. ", i + 1);
                String label = prefix + Component.translatable(steps[i].shortKey()).getString();
                String clipped = font.plainSubstrByWidth(label, rowW - 8);
                int color = selected ? 0xFF7DD3FC : hovered ? TEXT_PRIMARY : TEXT_SECONDARY;
                guiGraphics.drawString(font, clipped, rowRect.getX() + 5, rowRect.getY() + 3, color, false);
            }
        } else {
            maxBodyScroll = Math.max(0, contentHeight - visibleH);
            bodyScroll = Mth.clamp(bodyScroll, 0, maxBodyScroll);
            int ly = bodyRect.getY() + 1 - bodyScroll;
            for (FormattedCharSequence line : bodyLines) {
                if (ly + LINE_HEIGHT >= bodyRect.getY() && ly <= bodyRect.getY() + bodyRect.getHeight()) {
                    guiGraphics.drawString(font, line, bodyRect.getX(), ly, TEXT_SECONDARY, false);
                }
                ly += LINE_HEIGHT;
            }
        }
        guiGraphics.disableScissor();

        // 细滚动条指示器
        int activeMaxScroll = showingIndex ? maxIndexScroll : maxBodyScroll;
        int activeScroll = showingIndex ? indexScroll : bodyScroll;
        if (activeMaxScroll > 0) {
            int trackX = bodyRect.getX() + bodyRect.getWidth() - 3;
            int trackY = bodyRect.getY();
            int trackH = bodyRect.getHeight();
            guiGraphics.fill(trackX, trackY, trackX + 3, trackY + trackH, 0x55334155);
            int thumbH = Math.max(14, Math.round((float) trackH * trackH / (trackH + activeMaxScroll)));
            int thumbY = trackY + Math.round((float) (trackH - thumbH) * activeScroll / activeMaxScroll);
            guiGraphics.fill(trackX, thumbY, trackX + 3, thumbY + thumbH, ACCENT_CYAN);
        }

        // 底栏：上一步 + 进度条 + 下一步/完成
        Component prevLabel = Component.translatable("gui.wcwt.guide.prev");
        Component nextLabel = Component.translatable(stepIndex + 1 < steps.length
                ? "gui.wcwt.guide.next" : "gui.wcwt.guide.done");
        int prevW = Math.max(46, font.width(prevLabel) + 12);
        int nextW = Math.max(46, font.width(nextLabel) + 12);
        int btnY = y + h - FOOTER_HEIGHT + 4;
        prevBtnRect = new Rect2i(x + 7, btnY, prevW, 16);
        nextBtnRect = new Rect2i(x + w - nextW - 7, btnY, nextW, 16);

        boolean canPrev = stepIndex > 0;
        drawPillButton(guiGraphics, font, prevBtnRect, prevLabel, false, canPrev,
                canPrev && contains(prevBtnRect, mouseX, mouseY));
        drawPillButton(guiGraphics, font, nextBtnRect, nextLabel, true, true,
                contains(nextBtnRect, mouseX, mouseY));

        int barX0 = prevBtnRect.getX() + prevBtnRect.getWidth() + 8;
        int barX1 = nextBtnRect.getX() - 8;
        if (barX1 - barX0 >= 24) {
            int barY = y + h - FOOTER_HEIGHT + 11;
            guiGraphics.fill(barX0, barY, barX1, barY + 3, 0xFF2D3748);
            int filled = Math.max(4, Math.round((float) (barX1 - barX0) * (stepIndex + 1) / steps.length));
            guiGraphics.fill(barX0, barY, barX0 + filled, barY + 3, ACCENT_CYAN);
        }
    }

    private void drawPillButton(GuiGraphics guiGraphics, Font font, Rect2i rect, Component label,
                                boolean primary, boolean enabled, boolean hovered) {
        int bg = !enabled ? BTN_BG_DISABLED
                : primary ? (hovered ? BTN_BG_PRIMARY_HOVER : BTN_BG_PRIMARY)
                : (hovered ? BTN_BG_HOVER : BTN_BG);
        int border = !enabled ? 0xFF2A3244 : primary ? 0xFF7DD3FC : (hovered ? ACCENT_CYAN : CARD_BORDER);
        int textColor = !enabled ? TEXT_MUTED : TEXT_PRIMARY;

        guiGraphics.fill(rect.getX(), rect.getY(), rect.getX() + rect.getWidth(), rect.getY() + rect.getHeight(), bg);
        drawBorder(guiGraphics, rect.getX(), rect.getY(),
                rect.getX() + rect.getWidth(), rect.getY() + rect.getHeight(), border);
        int textX = rect.getX() + (rect.getWidth() - font.width(label)) / 2;
        int textY = rect.getY() + (rect.getHeight() - font.lineHeight) / 2 + 1;
        guiGraphics.drawString(font, label, textX, textY, textColor, false);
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

    private static Rect2i placeCard(@Nullable Rect2i spotlight, int cardW, int cardH, int screenW, int screenH) {
        int pad = 8;
        if (spotlight == null) {
            return new Rect2i((screenW - cardW) / 2, (screenH - cardH) / 2, cardW, cardH);
        }
        int sx0 = spotlight.getX();
        int sy0 = spotlight.getY();
        int sx1 = sx0 + spotlight.getWidth();
        int sy1 = sy0 + spotlight.getHeight();
        int centerY = Mth.clamp(sy0 + (spotlight.getHeight() - cardH) / 2, pad, Math.max(pad, screenH - cardH - pad));
        int centerX = Mth.clamp(sx0 + (spotlight.getWidth() - cardW) / 2, pad, Math.max(pad, screenW - cardW - pad));

        // 1. 优先右侧
        if (sx1 + SPOTLIGHT_MARGIN + cardW <= screenW - pad) {
            return new Rect2i(sx1 + SPOTLIGHT_MARGIN, centerY, cardW, cardH);
        }
        // 2. 其次左侧
        if (sx0 - SPOTLIGHT_MARGIN - cardW >= pad) {
            return new Rect2i(sx0 - SPOTLIGHT_MARGIN - cardW, centerY, cardW, cardH);
        }
        // 3. 其次下方
        if (sy1 + SPOTLIGHT_MARGIN + cardH <= screenH - pad) {
            return new Rect2i(centerX, sy1 + SPOTLIGHT_MARGIN, cardW, cardH);
        }
        // 4. 其次上方
        if (sy0 - SPOTLIGHT_MARGIN - cardH >= pad) {
            return new Rect2i(centerX, sy0 - SPOTLIGHT_MARGIN - cardH, cardW, cardH);
        }
        // 5. 兜底：选离高亮区最远的半边，尽量少遮挡
        int rightSpace = screenW - sx1;
        int leftSpace = sx0;
        int bottomSpace = screenH - sy1;
        int topSpace = sy0;
        int x;
        int y;
        if (Math.max(rightSpace, leftSpace) >= Math.max(bottomSpace, topSpace)) {
            x = rightSpace >= leftSpace
                    ? Math.max(pad, screenW - cardW - pad)
                    : pad;
            y = centerY;
        } else {
            x = centerX;
            y = bottomSpace >= topSpace
                    ? Math.max(pad, screenH - cardH - pad)
                    : pad;
        }
        return new Rect2i(
                Mth.clamp(x, pad, Math.max(pad, screenW - cardW - pad)),
                Mth.clamp(y, pad, Math.max(pad, screenH - cardH - pad)),
                cardW, cardH);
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
