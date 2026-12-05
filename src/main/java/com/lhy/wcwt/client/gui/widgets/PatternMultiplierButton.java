package com.lhy.wcwt.client.gui.widgets;

import appeng.client.gui.style.Blitter;
import appeng.util.Icon;
import appeng.client.gui.widgets.ITooltip;
import com.lhy.wcwt.client.gui.WcwtTextRendering;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.List;

/**
 * 样板倍增/除法按钮
 * 用于调整样板编码中的数量；支持常规 17x16 与折叠紧凑 8x8 两种尺寸。
 */
public class PatternMultiplierButton extends Button implements ITooltip {
    private static final Identifier TEXTURE =
        Identifier.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_states.png");

    public enum MultiplierType {
        SWAP("⇄", "gui.wcwt.multiplier.swap"),       // 主副切换
        TIMES_2("×2", "gui.wcwt.multiplier.times2"), // x2
        TIMES_3("×3", "gui.wcwt.multiplier.times3"), // x3
        TIMES_5("×5", "gui.wcwt.multiplier.times5"), // x5
        EQUALS_1("=1", "gui.wcwt.multiplier.equals1"), // =1
        DIVIDE_2("÷2", "gui.wcwt.multiplier.divide2"), // /2
        DIVIDE_3("÷3", "gui.wcwt.multiplier.divide3"), // /3
        DIVIDE_5("÷5", "gui.wcwt.multiplier.divide5"); // /5

        private final String display;
        private final String translationKey;

        MultiplierType(String display, String translationKey) {
            this.display = display;
            this.translationKey = translationKey;
        }

        public String getDisplay() {
            return display;
        }

        public String getTranslationKey() {
            return translationKey;
        }
    }

    private final MultiplierType type;

    public PatternMultiplierButton(MultiplierType type, OnPress onPress) {
        this(type, 17, 16, onPress);
    }

    public PatternMultiplierButton(MultiplierType type, int width, int height, OnPress onPress) {
        super(0, 0, width, height, Component.empty(), onPress, Button.DEFAULT_NARRATION);
        this.type = type;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partial) {
        if (!visible) return;
        boolean pressedLook = isHovered();
        int w = getWidth();
        int h = getHeight();

        if (w == 17 && h == 16) {
            int bgSrcX = pressedLook ? 224 : 192;
            int bgSrcY = 160;
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, getX(), getY(), bgSrcX, bgSrcY, 17, 16, 256, 256);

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
        Blitter.icon(bgIcon).dest(getX(), getY(), w, h).blit(guiGraphics);

        renderMiniGlyph(guiGraphics, getX(), getY(), w, h, pressedLook);
    }

    private void renderMiniGlyph(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean hovered) {
        String[] glyph = miniGlyphPattern(type);
        int glyphH = glyph.length;
        int glyphW = glyph[0].length();
        int color = hovered ? 0xFFF2F6FF : 0xFFFFFFFF;
        int shadow = 0xAA2A2E3D;
        var pose = g.pose();
        pose.pushMatrix();
        // Draw at 0.5x GUI scale inside the 6x6 inner region -> 12x12 sub-pixel canvas for razor-sharp symbols.
        float drawX = x + (w - glyphW * 0.5F) * 0.5F;
        float drawY = y + (h - glyphH * 0.5F) * 0.5F;
        pose.translate(drawX, drawY);
        pose.scale(0.5F, 0.5F);
        for (int row = 0; row < glyphH; row++) {
            String line = glyph[row];
            for (int col = 0; col < glyphW; col++) {
                if (line.charAt(col) == '#') {
                    g.fill(col + 1, row + 1, col + 2, row + 2, shadow);
                }
            }
        }
        for (int row = 0; row < glyphH; row++) {
            String line = glyph[row];
            for (int col = 0; col < glyphW; col++) {
                if (line.charAt(col) == '#') {
                    g.fill(col, row, col + 1, row + 1, color);
                }
            }
        }
        pose.popMatrix();
    }

    private static String[] miniGlyphPattern(MultiplierType type) {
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

    public MultiplierType getType() {
        return type;
    }
}
