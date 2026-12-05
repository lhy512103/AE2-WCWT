package com.lhy.wcwt.client.gui;

import com.lhy.wcwt.practice.WcwtPracticeChapter;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A draggable practice hint that leaves the highlighted control available to normal input. */
public final class WcwtPracticeOverlay {
    private static final int MARGIN = 6;
    private static final int GAP = 17;
    private static final int HEADER = 17;
    private static final int GOLD = 0xFFFFC45B;

    public record Hint(Component instruction, @Nullable Rect2i target, @Nullable Runnable action) {
        public Hint(String key, @Nullable Rect2i target, Object... args) {
            this(Component.translatable("gui.wcwt.practice." + key, args), target, null);
        }
    }

    private Screen screen;
    private Rect2i card;
    private Rect2i target;
    private Runnable action;
    private boolean dragging;
    private int grabX;
    private int grabY;
    private double anchorX = 0.5;
    private double anchorY;
    private boolean positioned;

    public void render(Screen screen, GuiGraphicsExtractor graphics, WcwtPracticeChapter chapter, Hint hint,
                       @Nullable Rect2i interfaceBounds, @Nullable Rect2i guideButton) {
        if (this.screen != screen) {
            dragging = false;
            this.screen = screen;
        }
        int cardWidth = Math.min(178, screen.width - 2 * MARGIN);
        if (cardWidth < 20 || screen.height < 48) {
            card = null;
            return;
        }
        var font = net.minecraft.client.Minecraft.getInstance().font;
        var lines = font.split(hint.instruction(), cardWidth - 14);
        int cardHeight = HEADER + lines.size() * 10 + 7;
        target = clip(hint.target(), screen.width, screen.height);
        action = hint.action();
        card = place(screen.width, screen.height, cardWidth, cardHeight, target, interfaceBounds, guideButton);
        int x = card.getX();
        int y = card.getY();
        int right = x + cardWidth;

        graphics.nextStratum();
        var pose = graphics.pose();
        pose.pushMatrix();

        if (target != null) {
            drawFocus(graphics, screen.width, screen.height);
            drawArrow(graphics);
        }
        graphics.fill(x + 2, y + 2, right + 2, y + cardHeight + 2, 0x9A000000);
        graphics.fill(x, y, right, y + cardHeight, 0xFF171E2B);
        graphics.fill(x + 1, y + 1, right - 1, y + HEADER, 0xFF353243);
        graphics.outline(x, y, cardWidth, cardHeight, GOLD);
        var title = font.plainSubstrByWidth(Component.translatable(chapter.textKey()).getString(), cardWidth - 24);
        graphics.text(font, title, x + 7, y + 5, GOLD, false);
        graphics.horizontalLine(right - 14, right - 7, y + 5, GOLD);
        graphics.horizontalLine(right - 14, right - 7, y + 8, GOLD);
        graphics.horizontalLine(right - 14, right - 7, y + 11, GOLD);
        int textY = y + HEADER + 2;
        int color = action == null ? 0xFFF4F4F4 : 0xFFC6E7FF;
        for (var line : lines) {
            graphics.text(font, line, x + 7, textY, color, false);
            textY += 10;
        }
        graphics.nextStratum();
        pose.popMatrix();
    }

    private Rect2i place(int width, int height, int w, int h, @Nullable Rect2i focus, @Nullable Rect2i bounds,
                         @Nullable Rect2i guideButton) {
        int x = MARGIN + (int) Math.round(anchorX * Math.max(0, width - w - 2 * MARGIN));
        int y = MARGIN + (int) Math.round(anchorY * Math.max(0, height - h - 2 * MARGIN));
        var preferred = clamp(x, y, w, h, width, height);
        if (positioned && area(preferred, focus) == 0 && area(preferred, guideButton) == 0) {
            return preferred;
        }
        var avoid = focus == null ? guideButton : focus;
        if (avoid == null) {
            return preferred;
        }
        var candidates = List.of(preferred,
                clamp(x, avoid.getY() - h - GAP, w, h, width, height),
                clamp(x, avoid.getY() + avoid.getHeight() + GAP, w, h, width, height),
                clamp(avoid.getX() - w - GAP, y, w, h, width, height),
                clamp(avoid.getX() + avoid.getWidth() + GAP, y, w, h, width, height),
                clamp(x, MARGIN, w, h, width, height), clamp(x, height - h - MARGIN, w, h, width, height),
                clamp(MARGIN, y, w, h, width, height), clamp(width - w - MARGIN, y, w, h, width, height),
                clamp(MARGIN, MARGIN, w, h, width, height), clamp(width - w - MARGIN, MARGIN, w, h, width, height),
                clamp(MARGIN, height - h - MARGIN, w, h, width, height),
                clamp(width - w - MARGIN, height - h - MARGIN, w, h, width, height));
        Rect2i best = preferred;
        int bestCost = Integer.MAX_VALUE;
        for (var candidate : candidates) {
            int cost = area(candidate, focus) * 1000 + area(candidate, guideButton) * 200
                    + (positioned ? 0 : area(candidate, bounds) / 42)
                    + Math.abs(candidate.getX() - x) + Math.abs(candidate.getY() - y);
            if (cost < bestCost) {
                bestCost = cost;
                best = candidate;
            }
        }
        return best;
    }

    private void drawFocus(GuiGraphicsExtractor graphics, int width, int height) {
        int left = target.getX();
        int top = target.getY();
        int right = left + target.getWidth();
        int bottom = top + target.getHeight();
        int shade = 0x570A0C12;
        graphics.fill(0, 0, width, top, shade);
        graphics.fill(0, bottom, width, height, shade);
        graphics.fill(0, top, left, bottom, shade);
        graphics.fill(right, top, width, bottom, shade);
        graphics.outline(left - 1, top - 1, target.getWidth() + 2, target.getHeight() + 2, GOLD);
        graphics.outline(left, top, target.getWidth(), target.getHeight(), 0xFFFFEDBD);
    }

    private void drawArrow(GuiGraphicsExtractor graphics) {
        int cx = target.getX() + target.getWidth() / 2;
        int cy = target.getY() + target.getHeight() / 2;
        int leftSpace = target.getX();
        int rightSpace = screen.width - target.getX() - target.getWidth();
        int topSpace = target.getY();
        int bottomSpace = screen.height - target.getY() - target.getHeight();
        int cardRight = card.getX() + card.getWidth();
        int cardBottom = card.getY() + card.getHeight();

        int x = cx;
        int y = cy;
        int rotation;
        if (cardBottom + 12 <= target.getY() || (topSpace >= 14 && bottomSpace < 14)) {
            y = target.getY() - 3;
            rotation = 0;
        } else if (card.getY() >= target.getY() + target.getHeight() + 12 || (topSpace < 14 && bottomSpace >= 14)) {
            y = target.getY() + target.getHeight() + 3;
            rotation = 180;
        } else if (cardRight + 12 <= target.getX() || rightSpace < 14 && leftSpace >= 14) {
            x = target.getX() - 3;
            rotation = -90;
        } else if (rightSpace >= 14) {
            x = target.getX() + target.getWidth() + 3;
            rotation = 90;
        } else {
            y = target.getY() - 3;
            rotation = 0;
        }
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.rotate((float) Math.toRadians(rotation));
        graphics.fill(-2, -12, 3, -4, GOLD);
        for (int i = 0; i < 6; i++) {
            graphics.horizontalLine(i - 5, 5 - i, i - 5, GOLD);
        }
        pose.popMatrix();
    }

    public boolean press(Screen screen, double x, double y, int button) {
        if (this.screen != screen || button != 0 || card == null || !card.contains((int) x, (int) y)) {
            return false;
        }
        if (y >= card.getY() + HEADER) {
            if (action == null) {
                return false;
            }
            action.run();
            return true;
        }
        dragging = true;
        grabX = (int) x - card.getX();
        grabY = (int) y - card.getY();
        return true;
    }

    public boolean drag(Screen screen, double x, double y, int button) {
        if (this.screen != screen || !dragging || card == null || button != 0) {
            return false;
        }
        anchorX = Mth.clamp((x - grabX - MARGIN) / Math.max(1, screen.width - card.getWidth() - 2 * MARGIN), 0, 1);
        anchorY = Mth.clamp((y - grabY - MARGIN) / Math.max(1, screen.height - card.getHeight() - 2 * MARGIN), 0, 1);
        positioned = true;
        return true;
    }

    public boolean release(Screen screen, double x, double y, int button) {
        if (this.screen != screen || !dragging || button != 0) {
            return false;
        }
        drag(screen, x, y, button);
        dragging = false;
        return true;
    }

    @Nullable
    public Rect2i bounds(Screen screen) {
        return this.screen == screen ? card : null;
    }

    @Nullable
    public Rect2i focusBounds(Screen screen) {
        return this.screen == screen ? target : null;
    }

    public void clearScreen() {
        screen = null;
        card = null;
        action = null;
        dragging = false;
    }

    private static Rect2i clamp(int x, int y, int w, int h, int width, int height) {
        return new Rect2i(Mth.clamp(x, MARGIN, Math.max(MARGIN, width - w - MARGIN)),
                Mth.clamp(y, MARGIN, Math.max(MARGIN, height - h - MARGIN)), w, h);
    }

    @Nullable
    private static Rect2i clip(@Nullable Rect2i box, int width, int height) {
        if (box == null) {
            return null;
        }
        int x = Math.max(1, box.getX());
        int y = Math.max(1, box.getY());
        int w = Math.min(width - 1, box.getX() + box.getWidth()) - x;
        int h = Math.min(height - 1, box.getY() + box.getHeight()) - y;
        return w > 0 && h > 0 ? new Rect2i(x, y, w, h) : null;
    }

    private static int area(Rect2i a, @Nullable Rect2i b) {
        if (b == null) {
            return 0;
        }
        return Math.max(0, Math.min(a.getX() + a.getWidth(), b.getX() + b.getWidth()) - Math.max(a.getX(), b.getX()))
                * Math.max(0, Math.min(a.getY() + a.getHeight(), b.getY() + b.getHeight()) - Math.max(a.getY(), b.getY()));
    }
}
