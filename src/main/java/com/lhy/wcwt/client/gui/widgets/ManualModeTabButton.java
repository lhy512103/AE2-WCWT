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
 * 折叠模式下手动工作区底部的 4 模式标签按钮（工作台 / 铁砧 / 锻造台 / 切石机）。
 */
public class ManualModeTabButton extends Button implements ITooltip {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_states.png");

    private static final int TAB_W = 25;
    private static final int TAB_H = 12;
    private static final int TAB_UNSELECTED_U = 64;
    private static final int TAB_SELECTED_U = 97;
    private static final int TAB_V = 192;

    private static final int ICON_W = 9;
    private static final int ICON_H = 7;

    private final int iconU;
    private final int iconV;
    private final Component tooltip;
    private final BooleanSupplier selectedSupplier;

    public ManualModeTabButton(int iconU, int iconV, Component tooltip,
                               BooleanSupplier selectedSupplier, OnPress onPress) {
        super(0, 0, TAB_W, TAB_H, Component.empty(), onPress, Button.DEFAULT_NARRATION);
        this.iconU = iconU;
        this.iconV = iconV;
        this.tooltip = tooltip;
        this.selectedSupplier = selectedSupplier;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partial) {
        if (!visible) {
            return;
        }
        boolean selected = selectedSupplier.getAsBoolean();
        int bgU = selected ? TAB_SELECTED_U : TAB_UNSELECTED_U;
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, getX(), getY(), bgU, TAB_V, TAB_W, TAB_H, 256, 256);

        int iconX = getX() + (TAB_W - ICON_W) / 2;
        int iconY = getY() + (selected ? 1 : 2);
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, iconX, iconY, iconU, iconV, ICON_W, ICON_H, 256, 256);
    }

    @Override
    public List<Component> getTooltipMessage() {
        return List.of(tooltip);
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
