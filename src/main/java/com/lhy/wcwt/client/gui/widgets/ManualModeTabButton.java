package com.lhy.wcwt.client.gui.widgets;

import appeng.client.gui.widgets.ITooltip;
import com.lhy.wcwt.util.ResourceLocationCompat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * 手动工作区页签（工作台 / 铁砧 / 锻造台 / 切石机），挂在工作区下沿。
 *
 * <p>高度 ≥ 14 时按 AE2 1.20 页签绘制：圆角下沿、未选中略暗并内缩 1px，选中页签与上方工作区同色并向上贯通；
 * 图标按 12px 绘制，四周留白。更小的尺寸（1.21 风格资源包）与远端 main 一致，使用 wcwt_states.png 的 25×12 页签贴图与 9×7 像素图标。</p>
 */
public final class ManualModeTabButton extends Button implements ITooltip {
    public static final int WIDTH = 17;
    public static final int HEIGHT = 16;

    private static final ResourceLocation STATES_TEXTURE =
            ResourceLocationCompat.id("ae2", "textures/guis/wcwt/wcwt_states.png");
    private static final int COMPACT_TAB_W = 25;
    private static final int COMPACT_TAB_H = 12;
    private static final int COMPACT_TAB_UNSELECTED_U = 64;
    private static final int COMPACT_TAB_SELECTED_U = 97;
    private static final int COMPACT_TAB_V = 192;
    private static final int COMPACT_ICON_W = 9;
    private static final int COMPACT_ICON_H = 7;

    private static final int OUTLINE = 0xFF373737;
    private static final int LIGHT = 0xFFFFFFFF;
    private static final int SHADOW = 0xFF555555;
    private static final int PANEL = 0xFFC6C6C6;
    private static final int INACTIVE = 0xFFA9A9A9;
    private static final int INACTIVE_HOVER = 0xFFB9B9B9;
    private static final float ICON_SCALE = 0.75F;

    private final ItemStack icon;
    private final int compactIconU;
    private final int compactIconV;
    private final BooleanSupplier selected;

    public ManualModeTabButton(ItemStack icon, int compactIconU, int compactIconV,
                               BooleanSupplier selected, OnPress onPress) {
        super(0, 0, WIDTH, HEIGHT, icon.getHoverName(), onPress, DEFAULT_NARRATION);
        this.icon = icon;
        this.compactIconU = compactIconU;
        this.compactIconV = compactIconV;
        this.selected = selected;
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (height >= 14) {
            renderPageTab(graphics);
        } else {
            renderCompact(graphics);
        }
    }

    private void renderPageTab(GuiGraphics g) {
        int x = getX();
        int r = x + width;
        boolean active = selected.getAsBoolean();
        int y = getY() + (active ? 0 : 1);
        int b = getY() + height;

        g.fill(x, y, x + 1, b - 1, OUTLINE);
        g.fill(r - 1, y, r, b - 1, OUTLINE);
        g.fill(x + 1, b - 1, r - 1, b, OUTLINE);
        int face = active ? PANEL : isHoveredOrFocused() ? INACTIVE_HOVER : INACTIVE;
        g.fill(x + 1, y, r - 1, b - 1, face);
        g.fill(x + 1, y, x + 2, b - 2, LIGHT);
        g.fill(r - 2, y + (active ? 0 : 1), r - 1, b - 1, SHADOW);
        g.fill(x + 2, b - 2, r - 1, b - 1, SHADOW);
        if (!active) {
            g.fill(x, y, r, y + 1, OUTLINE);
        }

        int size = Math.round(16 * ICON_SCALE);
        float iconX = x + (width - size) / 2.0F;
        float iconY = getY() + (height - size) / 2.0F + (active ? 0 : 1);
        var pose = g.pose();
        pose.pushPose();
        pose.translate(iconX, iconY, 0);
        pose.scale(ICON_SCALE, ICON_SCALE, 1.0F);
        g.renderFakeItem(icon, 0, 0);
        pose.popPose();
    }

    private void renderCompact(GuiGraphics graphics) {
        boolean activeTab = selected.getAsBoolean();
        int bgU = activeTab ? COMPACT_TAB_SELECTED_U : COMPACT_TAB_UNSELECTED_U;
        graphics.blit(STATES_TEXTURE, getX(), getY(), bgU, COMPACT_TAB_V,
                COMPACT_TAB_W, COMPACT_TAB_H, 256, 256);

        int iconX = getX() + (COMPACT_TAB_W - COMPACT_ICON_W) / 2;
        int iconY = getY() + (activeTab ? 1 : 2);
        graphics.blit(STATES_TEXTURE, iconX, iconY, compactIconU, compactIconV,
                COMPACT_ICON_W, COMPACT_ICON_H, 256, 256);
    }

    @Override
    public List<Component> getTooltipMessage() {
        return List.of(getMessage());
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
