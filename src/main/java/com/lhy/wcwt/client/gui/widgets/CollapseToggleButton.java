package com.lhy.wcwt.client.gui.widgets;

import appeng.client.gui.widgets.ITooltip;
import com.lhy.wcwt.client.gui.WcwtAe2Textures;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * 终端折叠/展开切换按钮，固定位于右侧扩展UI按钮列首位；按钮面与 {@link ExtendedUIButton} 一致，
 * 底框由扩展按钮列统一绘制。
 *
 * 图标（wcwt_states.png，14×14）：折叠 (112, 48)，展开 (128, 48)。
 */
public class CollapseToggleButton extends Button implements ITooltip {
    private static final int THEMED_Z_OFFSET = 40;

    private static final ResourceLocation TEXTURE =
            com.lhy.wcwt.util.ResourceLocationCompat.id("ae2", "textures/guis/wcwt/wcwt_states.png");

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
    public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partial) {
        if (!visible) {
            return;
        }
        var pose = guiGraphics.pose();
        pose.pushPose();
        if (WcwtAe2Textures.usingThemedExtraPanels()) {
            pose.translate(0, 0, THEMED_Z_OFFSET);
        }

        boolean highlighted = isHovered();
        int btnU = highlighted ? BTN_U_HOVERED : BTN_U_NORMAL;
        guiGraphics.blit(TEXTURE, getX() - 1, getY(), btnU, BTN_V, BTN_W, BTN_H, 256, 256);

        int iconU = collapsedSupplier.getAsBoolean() ? ICON_EXPAND_U : ICON_COLLAPSE_U;
        int iconOffsetX = (BTN_W - ICON_W) / 2 - 1;
        int iconOffsetY = (BTN_H - ICON_H) / 2;
        guiGraphics.blit(TEXTURE, getX() - 1 + iconOffsetX, getY() + iconOffsetY,
                iconU, ICON_V, ICON_W, ICON_H, 256, 256);
        pose.popPose();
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
