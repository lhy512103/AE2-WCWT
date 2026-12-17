package com.lhy.wcwt.client.gui.widgets;

import appeng.client.gui.Icon;
import appeng.client.gui.widgets.ITooltip;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

/** A button that is a part of a texture, or that shows an icon on a small toolbar button of AE2. */
public final class IconButton extends Button implements ITooltip {
    /** A part of a 256x256 texture, with another one for the button below the mouse. */
    public record Sprite(ResourceLocation texture, int u, int v, int hoveredU, int hoveredV, int width, int height) {
    }

    private final @Nullable Sprite sprite;
    private final @Nullable Supplier<Icon> icon;
    private final boolean onToolbarButton;
    private int iconOffsetY;
    private List<Component> tooltip;

    private IconButton(int width, int height, @Nullable Sprite sprite, @Nullable Supplier<Icon> icon,
                       boolean onToolbarButton, Component name, Runnable onPress) {
        super(0, 0, width, height, name, button -> onPress.run(), DEFAULT_NARRATION);
        this.sprite = sprite;
        this.icon = icon;
        this.onToolbarButton = onToolbarButton;
        tooltip = List.of(name);
    }

    /** The texture is the whole button. */
    public static IconButton of(Sprite sprite, Component name, Runnable onPress) {
        return new IconButton(sprite.width, sprite.height, sprite, null, false, name, onPress);
    }

    public static IconButton onToolbarButton(int size, Sprite sprite, Component name, Runnable onPress) {
        return new IconButton(size, size, sprite, null, true, name, onPress);
    }

    public static IconButton onToolbarButton(int size, Supplier<Icon> icon, Component name, Runnable onPress) {
        return new IconButton(size, size, null, icon, true, name, onPress);
    }

    public IconButton setIconOffsetY(int iconOffsetY) {
        this.iconOffsetY = iconOffsetY;
        return this;
    }

    public IconButton setTooltipLines(List<Component> tooltip) {
        this.tooltip = tooltip;
        return this;
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (onToolbarButton) {
            var background = isHovered() ? Icon.TOOLBAR_BUTTON_BACKGROUND_HOVER : Icon.TOOLBAR_BUTTON_BACKGROUND;
            renderScaled(graphics, getX(), getY(), width / 18.0F, height / 20.0F,
                    () -> background.getBlitter().dest(0, 0).blit(graphics));
        }
        if (icon != null) {
            var current = icon.get();
            renderInside(graphics, current.width, current.height, false,
                    () -> current.getBlitter().dest(0, 0).blit(graphics));
        } else if (sprite != null) {
            int u = isHovered() ? sprite.hoveredU : sprite.u;
            int v = isHovered() ? sprite.hoveredV : sprite.v;
            if (onToolbarButton) {
                renderInside(graphics, sprite.width, sprite.height, true,
                        () -> graphics.blit(sprite.texture, 0, 0, u, v, sprite.width, sprite.height, 256, 256));
            } else {
                graphics.blit(sprite.texture, getX(), getY(), u, v, sprite.width, sprite.height, 256, 256);
            }
        }
    }

    /** Shrinks something to the area within the border of the button. */
    private void renderInside(GuiGraphics graphics, int contentWidth, int contentHeight, boolean round,
                              Runnable renderer) {
        float scale = Math.min((float) (width - 2) / contentWidth, (float) (height - 2) / contentHeight);
        int scaledWidth = round ? Math.round(contentWidth * scale) : (int) (contentWidth * scale);
        int scaledHeight = round ? Math.round(contentHeight * scale) : (int) (contentHeight * scale);
        renderScaled(graphics, getX() + (width - scaledWidth) / 2,
                getY() + (height - scaledHeight) / 2 + iconOffsetY, scale, scale, renderer);
    }

    private static void renderScaled(GuiGraphics graphics, int x, int y, float scaleX, float scaleY,
                                     Runnable renderer) {
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(scaleX, scaleY, 1.0F);
        renderer.run();
        pose.popPose();
    }

    @Override
    public List<Component> getTooltipMessage() {
        return tooltip;
    }

    @Override
    public Rect2i getTooltipArea() {
        return new Rect2i(getX(), getY(), width, height);
    }

    @Override
    public boolean isTooltipAreaVisible() {
        return visible;
    }
}
