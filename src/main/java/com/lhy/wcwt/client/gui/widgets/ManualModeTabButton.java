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
 * 手动工作区模式切换按钮（工作台 / 锻造台 / 铁砧 / 切石机）。
 *
 * <p>尺寸由界面 JSON 决定：高度 ≥ 16 时按 AE2 1.20 风格绘制凸起按钮 + 完整方块图标，
 * 选中时呈按下的凹槽样式；更小的尺寸（1.21 风格资源包）退回半尺寸图标的扁标签。</p>
 */
public final class ManualModeTabButton extends Button implements ITooltip {
    public static final int WIDTH = 18;
    public static final int HEIGHT = 18;

    private static final int OUTLINE = 0xFF373737;
    private static final int LIGHT = 0xFFFFFFFF;
    private static final int SHADOW = 0xFF555555;

    private final ItemStack icon;
    private final BooleanSupplier selected;

    public ManualModeTabButton(ItemStack icon, BooleanSupplier selected, OnPress onPress) {
        super(0, 0, WIDTH, HEIGHT, icon.getHoverName(), onPress, DEFAULT_NARRATION);
        this.icon = icon;
        this.selected = selected;
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (height >= 16) {
            renderFullSize(graphics);
        } else {
            renderCompact(graphics);
        }
    }

    private void renderFullSize(GuiGraphics graphics) {
        int x = getX();
        int y = getY();
        int r = x + width;
        int b = y + height;
        boolean activeTab = selected.getAsBoolean();
        graphics.fill(x, y, r, b, OUTLINE);
        if (activeTab) {
            // 按下：与槽位一致的凹陷（左上深、右下亮）。
            graphics.fill(x + 1, y + 1, r - 1, b - 1, 0xFF8B8B8B);
            graphics.fill(x + 1, y + 1, r - 1, y + 2, SHADOW);
            graphics.fill(x + 1, y + 1, x + 2, b - 1, SHADOW);
            graphics.fill(x + 2, b - 2, r - 1, b - 1, LIGHT);
            graphics.fill(r - 2, y + 2, r - 1, b - 1, LIGHT);
        } else {
            int face = isHoveredOrFocused() ? 0xFFDADADA : 0xFFC6C6C6;
            graphics.fill(x + 1, y + 1, r - 1, b - 1, face);
            graphics.fill(x + 1, y + 1, r - 2, y + 2, LIGHT);
            graphics.fill(x + 1, y + 1, x + 2, b - 2, LIGHT);
            graphics.fill(x + 2, b - 2, r - 1, b - 1, SHADOW);
            graphics.fill(r - 2, y + 2, r - 1, b - 1, SHADOW);
        }
        int iconX = x + (width - 16) / 2;
        int iconY = y + (height - 16) / 2;
        graphics.renderFakeItem(icon, iconX, iconY);
    }

    private void renderCompact(GuiGraphics graphics) {
        int x = getX();
        int y = getY();
        boolean activeTab = selected.getAsBoolean();
        graphics.fill(x, y, x + width, y + height, isFocused() ? 0xFFFFFFFF : 0xFF555555);
        int background = activeTab ? 0xFFD6D6D6 : isHovered() ? 0xFFB7B7B7 : 0xFF949494;
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, background);
        if (activeTab) {
            graphics.fill(x + 1, y + height - 2, x + width - 1, y + height - 1, 0xFFF2F2F2);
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
