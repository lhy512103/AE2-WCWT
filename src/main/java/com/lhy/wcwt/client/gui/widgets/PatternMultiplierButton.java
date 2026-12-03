package com.lhy.wcwt.client.gui.widgets;

import appeng.client.gui.widgets.ITooltip;
import com.lhy.wcwt.client.gui.WcwtTextRendering;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * 样板倍增/除法按钮
 * 用于调整样板编码中的数量
 */
public class PatternMultiplierButton extends Button implements ITooltip {
    private static final ResourceLocation TEXTURE = 
        ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_states.png");
    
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
    public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partial) {
        if (!visible) return;
        boolean pressedLook = isHovered();
        int w = getWidth();
        int h = getHeight();

        if (w == 17 && h == 16) {
            int bgSrcX = pressedLook ? 224 : 192;
            int bgSrcY = 160;
            guiGraphics.blit(TEXTURE, getX(), getY(), bgSrcX, bgSrcY, 17, 16, 256, 256);
        } else {
            int x0 = getX();
            int y0 = getY();
            int fill = pressedLook ? 0xFF6B7390 : 0xFF8B91AC;
            int topLight = pressedLook ? 0xFF474C63 : 0xFFB8BDD2;
            int bottomDark = pressedLook ? 0xFFB0B5CA : 0xFF555B75;
            guiGraphics.fill(x0, y0, x0 + w, y0 + h, 0xFF3E4257);
            guiGraphics.fill(x0 + 1, y0 + 1, x0 + w - 1, y0 + h - 1, fill);
            guiGraphics.hLine(x0 + 1, x0 + w - 2, y0 + 1, topLight);
            guiGraphics.vLine(x0 + 1, y0 + 1, y0 + h - 2, topLight);
            guiGraphics.hLine(x0 + 1, x0 + w - 2, y0 + h - 2, bottomDark);
            guiGraphics.vLine(x0 + w - 2, y0 + 1, y0 + h - 2, bottomDark);
        }

        // 在按钮上绘制文本
        var font = net.minecraft.client.Minecraft.getInstance().font;
        var text = type.getDisplay();
        int textColor = pressedLook ? 0xE6E6E6 : 0xFFFFFF;

        float baseScale = (w == 17 && h == 16) ? 1.0F : 0.72F;
        float scale = WcwtTextRendering.scale(baseScale);
        float textX = getX() + (w - font.width(text) * scale) / 2.0F;
        float textY = getY() + (h - font.lineHeight * scale) / 2.0F + (pressedLook ? 0.5F : 0.0F);
        WcwtTextRendering.drawString(guiGraphics, font, text, textX, textY, textColor, true);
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
