package com.lhy.wcwt.client.gui.widgets;

import appeng.client.gui.Icon;
import appeng.client.gui.widgets.ITooltip;
import com.lhy.wcwt.client.gui.WcwtTextRendering;
import com.lhy.wcwt.pattern.PatternMultiplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * 样板倍增/除法按钮
 * 用于调整样板编码中的数量；支持常规 17x16 与折叠紧凑 8x8 两种尺寸。
 */
public class PatternMultiplierButton extends Button implements ITooltip {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_states.png");

    private final PatternMultiplier type;

    public PatternMultiplierButton(PatternMultiplier type, OnPress onPress) {
        this(type, 17, 16, onPress);
    }

    public PatternMultiplierButton(PatternMultiplier type, int width, int height, OnPress onPress) {
        super(0, 0, width, height, Component.empty(), onPress, Button.DEFAULT_NARRATION);
        this.type = type;
    }

    @Override
    public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partial) {
        if (!visible) return;
        boolean pressedLook = isHovered();
        int w = getWidth();
        int h = getHeight();

        if (w == 17 && h == 16) {
            int bgSrcX = pressedLook ? 224 : 192;
            int bgSrcY = 160;
            guiGraphics.blit(TEXTURE, getX(), getY(), bgSrcX, bgSrcY, 17, 16, 256, 256);

            var font = net.minecraft.client.Minecraft.getInstance().font;
            var text = type.getDisplay();
            int textColor = pressedLook ? 0xA0A0A0 : 0xFFFFFF;
            float scale = WcwtTextRendering.scale(1.0F);
            float textX = getX() + (17 - font.width(text) * scale) / 2.0F;
            float textY = getY() + (16 - font.lineHeight * scale) / 2.0F + (pressedLook ? 1 : 0);
            WcwtTextRendering.drawString(guiGraphics, font, text, textX, textY, textColor, true);
            return;
        }

        // Compact 8x8 button matching AE2 toolbar button style (same as uncollapsed manual mode buttons).
        Icon bgIcon = pressedLook ? Icon.TOOLBAR_BUTTON_BACKGROUND_HOVER : Icon.TOOLBAR_BUTTON_BACKGROUND;
        bgIcon.getBlitter().dest(getX(), getY(), w, h).blit(guiGraphics);

        renderMiniGlyph(guiGraphics, getX(), getY(), w, h, pressedLook);
    }

    private void renderMiniGlyph(GuiGraphics g, int x, int y, int w, int h, boolean hovered) {
        String[] glyph = miniGlyphPattern(type);
        // Two pixels of the glyph for each one of the interface make it small and still sharp.
        float drawX = x + (w - glyph[0].length() * 0.5F) * 0.5F;
        float drawY = y + (h - glyph.length * 0.5F) * 0.5F;
        var pose = g.pose();
        pose.pushPose();
        pose.translate(drawX, drawY, 0);
        pose.scale(0.5F, 0.5F, 1.0F);
        g.drawManaged(() -> {
            fillGlyph(g, glyph, 1, 0xAA2A2E3D);
            fillGlyph(g, glyph, 0, hovered ? 0xFFF2F6FF : 0xFFFFFFFF);
        });
        pose.popPose();
    }

    private static void fillGlyph(GuiGraphics g, String[] glyph, int offset, int color) {
        for (int row = 0; row < glyph.length; row++) {
            for (int col = 0; col < glyph[row].length(); col++) {
                if (glyph[row].charAt(col) == '#') {
                    int left = col + offset;
                    int top = row + offset;
                    g.fill(left, top, left + 1, top + 1, color);
                }
            }
        }
    }

    private static String[] miniGlyphPattern(PatternMultiplier type) {
        return switch (type) {
            case EQUALS_1 -> new String[] {
                    "......#..",
                    "####.##..",
                    "......#..",
                    "####..#..",
                    ".....###."
            };
            case SWAP -> new String[] {
                    ".....#...",
                    "#######..",
                    ".....#...",
                    "..#......",
                    ".#######.",
                    "..#......"
            };
            case TIMES_2 -> new String[] {
                    "......###",
                    "#...#...#",
                    ".#.#..###",
                    "..#...#..",
                    ".#.#..###"
            };
            case TIMES_3 -> new String[] {
                    "......###",
                    "#...#...#",
                    ".#.#..###",
                    "..#.....#",
                    ".#.#..###"
            };
            case TIMES_5 -> new String[] {
                    "......###",
                    "#...#.#..",
                    ".#.#..###",
                    "..#.....#",
                    ".#.#..###"
            };
            case DIVIDE_2 -> new String[] {
                    "..#...###",
                    "........#",
                    "#####.###",
                    "......#..",
                    "..#...###"
            };
            case DIVIDE_3 -> new String[] {
                    "..#...###",
                    "........#",
                    "#####.###",
                    "........#",
                    "..#...###"
            };
            case DIVIDE_5 -> new String[] {
                    "..#...###",
                    "......#..",
                    "#####.###",
                    "........#",
                    "..#...###"
            };
        };
    }

    @Override
    public List<Component> getTooltipMessage() {
        return List.of(Component.translatable(type.getTranslationKey()));
    }

    @Override
    public Rect2i getTooltipArea() {
        return new Rect2i(getX(), getY(), getWidth(), getHeight());
    }

    @Override
    public boolean isTooltipAreaVisible() {
        return visible;
    }

    public PatternMultiplier getType() {
        return type;
    }
}
