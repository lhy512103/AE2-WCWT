package com.lhy.wcwt.client.gui.widgets;

import appeng.client.gui.widgets.ITooltip;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.BooleanSupplier;

public final class ManualModeTabButton extends Button implements ITooltip {
    public static final int WIDTH = 20;
    public static final int HEIGHT = 12;
    private final ItemStack icon;
    private final BooleanSupplier selected;

    public ManualModeTabButton(ItemStack icon, BooleanSupplier selected, OnPress onPress) {
        super(0, 0, WIDTH, HEIGHT, icon.getHoverName(), onPress, DEFAULT_NARRATION);
        this.icon = icon;
        this.selected = selected;
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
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
        pose.translate(x + 6, y + 2, 0);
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
