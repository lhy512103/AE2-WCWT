package com.lhy.wcwt.client.gui.widgets;

import net.minecraft.client.renderer.RenderPipelines;
import appeng.client.gui.widgets.ITooltip;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * 终端折叠/展开切换按钮，位于右侧扩展UI按钮列首个固定位置，底图与按钮面样式与 {@link ExtendedUIButton} 一致。
 */
public class CollapseToggleButton extends Button implements ITooltip {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_states.png");

    private static final int BG_U = 0;
    private static final int BG_V = 128;
    private static final int BG_W = 28;
    private static final int BG_H = 27;

    private static final int BTN_V = 128;
    private static final int BTN_U_NORMAL = 128;
    private static final int BTN_U_HOVERED = 160;
    private static final int BTN_W = 20;
    private static final int BTN_H = 17;

    private static final int ICON_COLLAPSE_U = 112;
    private static final int ICON_EXPAND_U = 128;
    private static final int ICON_V = 48;
    private static final int ICON_W = 14;
    private static final int ICON_H = 14;

    private final BooleanSupplier collapsedSupplier;

    public CollapseToggleButton(BooleanSupplier collapsedSupplier, OnPress onPress) {
        super(0, 0, BTN_W, BTN_H, Component.empty(), onPress, Button.DEFAULT_NARRATION);
        this.collapsedSupplier = collapsedSupplier;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partial) {
        if (!visible) {
            return;
        }
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, getX() - 4, getY() - 4, BG_U, BG_V, BG_W, BG_H, 256, 256);

        boolean collapsed = collapsedSupplier.getAsBoolean();
        boolean highlighted = isHovered();
        int btnU = highlighted ? BTN_U_HOVERED : BTN_U_NORMAL;
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, getX() - 1, getY(), btnU, BTN_V, BTN_W, BTN_H, 256, 256);

        int iconU = collapsed ? ICON_EXPAND_U : ICON_COLLAPSE_U;
        int iconOffsetX = (BTN_W - ICON_W) / 2 - 1;
        int iconOffsetY = (BTN_H - ICON_H) / 2 - 1;
        int pressOffsetY = highlighted ? 1 : 0;
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, getX() - 1 + iconOffsetX, getY() + iconOffsetY + pressOffsetY,
                iconU, ICON_V, ICON_W, ICON_H, 256, 256);
    }

    @Override
    public List<Component> getTooltipMessage() {
        return List.of(Component.translatable(collapsedSupplier.getAsBoolean()
                ? "gui.wcwt.extended_ui.expand_terminal"
                : "gui.wcwt.extended_ui.collapse_terminal"));
    }

    @Override
    public Rect2i getTooltipArea() {
        return new Rect2i(getX(), getY(), BTN_W, BTN_H);
    }

    @Override
    public boolean isTooltipAreaVisible() {
        return visible;
    }
}
