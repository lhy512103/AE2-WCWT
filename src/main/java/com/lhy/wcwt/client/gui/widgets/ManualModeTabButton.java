package com.lhy.wcwt.client.gui.widgets;

import appeng.client.gui.widgets.ITooltip;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * 手动工作区页签（工作台 / 锻造台 / 铁砧 / 切石机），挂在工作区下沿。
 *
 * <p>高度 ≥ 14 时按 AE2 1.20 页签绘制：圆角下沿、未选中略暗并内缩 1px，选中页签与上方工作区同色并向上贯通；
 * 图标按 12px 绘制，四周留白。更小的尺寸（1.21 风格资源包）退回扁标签。</p>
 */
public final class ManualModeTabButton extends Button implements ITooltip {
    public static final int WIDTH = 17;
    public static final int HEIGHT = 16;

    private static final int OUTLINE = 0xFF373737;
    private static final int LIGHT = 0xFFFFFFFF;
    private static final int SHADOW = 0xFF555555;
    private static final int PANEL = 0xFFC6C6C6;
    private static final int INACTIVE = 0xFFA9A9A9;
    private static final int INACTIVE_HOVER = 0xFFB9B9B9;
    private static final float ICON_SCALE = 0.75F;

    private final ItemStack icon;
    private final BooleanSupplier selected;

    public ManualModeTabButton(ItemStack icon, BooleanSupplier selected, OnPress onPress) {
        super(0, 0, WIDTH, HEIGHT, icon.getHoverName(), onPress, DEFAULT_NARRATION);
        this.icon = icon;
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
        // 未选中页签整体下移 1px、缩短 1px，看起来位于选中页签之后。
        int y = getY() + (active ? 0 : 1);
        int b = getY() + height;

        // 外框：左、右、下（下沿两角切掉形成圆角）
        g.fill(x, y, x + 1, b - 1, OUTLINE);
        g.fill(r - 1, y, r, b - 1, OUTLINE);
        g.fill(x + 1, b - 1, r - 1, b, OUTLINE);
        int face = active ? PANEL : isHoveredOrFocused() ? INACTIVE_HOVER : INACTIVE;
        g.fill(x + 1, y, r - 1, b - 1, face);
        // 斜面：左亮、右下暗
        g.fill(x + 1, y, x + 2, b - 2, LIGHT);
        g.fill(r - 2, y + (active ? 0 : 1), r - 1, b - 1, SHADOW);
        g.fill(x + 2, b - 2, r - 1, b - 1, SHADOW);
        if (!active) {
            // 未选中页签顶边是一道暗线，把它和上方工作区隔开。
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
        int x = getX();
        int y = getY();
        int r = x + width;
        int b = y + height;
        boolean activeTab = selected.getAsBoolean();
        // 1.21 AE2 蓝灰风格页签：挂在手动工作区下沿托槽内。
        int border = isFocused() ? 0xFFF2F2F2 : 0xFF696D88;
        int face = activeTab ? 0xFFADB0C4 : isHovered() ? 0xFF9A9FB4 : 0xFF878FA5;
        graphics.fill(x, y, r, b, border);
        graphics.fill(x + 1, activeTab ? y : y + 1, r - 1, b - 1, face);
        if (activeTab) {
            graphics.fill(x + 1, y, x + 2, b - 1, 0xFFF2F2F2);
            graphics.fill(x + 1, b - 2, r - 1, b - 1, 0xFF696D88);
        }
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(x + (width - 8) / 2.0F, y + (height - 8) / 2.0F, 0);
        pose.scale(0.5F, 0.5F, 1.0F);
        graphics.renderFakeItem(icon, 0, 0);
        pose.popPose();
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
