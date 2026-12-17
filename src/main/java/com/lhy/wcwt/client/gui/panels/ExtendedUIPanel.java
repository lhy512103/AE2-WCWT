package com.lhy.wcwt.client.gui.panels;

import appeng.api.stacks.AEKey;
import appeng.client.gui.Icon;
import appeng.client.gui.widgets.ITooltip;
import com.lhy.wcwt.client.gui.WcwtTextRendering;
import com.lhy.wcwt.client.gui.panels.ExtendedPanelLayout.Rect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * A panel at the lower right corner of the terminal. It is no AE2 screen, so it places its own widgets. Real slots
 * stay with the terminal, which asks the panel where to put them.
 */
public abstract class ExtendedUIPanel implements Renderable, GuiEventListener, ITooltip {
    private static final int HOVERED_SLOT_COLOR = 0x80FFFFFF;

    private record Child(AbstractWidget widget, int left, int top) {
    }

    private final ResourceLocation texture;
    private final int width;
    private final int height;
    private final List<Child> children = new ArrayList<>();
    private int x;
    private int y;
    private boolean visible;
    private Runnable onClose = () -> {
    };
    private List<Component> tooltip = List.of();
    private Rect2i tooltipArea = new Rect2i(0, 0, 0, 0);

    protected ExtendedUIPanel(ResourceLocation texture, int width, int height, Rect returnButton) {
        this.texture = texture;
        this.width = width;
        this.height = height;
        addChild(new ReturnButton(returnButton.width(), returnButton.height(), () -> onClose.run()),
                returnButton.left(), returnButton.top());
    }

    /** Adds a widget that moves along with the panel. */
    final void addChild(AbstractWidget widget, int left, int top) {
        children.add(new Child(widget, left, top));
        widget.setPosition(x + left, y + top);
    }

    public final void setOnClose(Runnable onClose) {
        this.onClose = onClose;
    }

    public final void setPosition(int x, int y) {
        this.x = x;
        this.y = y;
        children.forEach(child -> child.widget.setPosition(x + child.left, y + child.top));
        moved();
    }

    /** Called when the panel has another position than before. */
    protected void moved() {
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    public final boolean isVisible() {
        return visible;
    }

    public final int getX() {
        return x;
    }

    public final int getY() {
        return y;
    }

    public final int getWidth() {
        return width;
    }

    public final int getHeight() {
        return height;
    }

    public final Rect2i getBounds() {
        return new Rect2i(x, y, width, height);
    }

    /** Turns an area of the panel into one of the window. */
    final Rect2i area(int left, int top, int width, int height) {
        return new Rect2i(x + left, y + top, width, height);
    }

    final Rect2i area(Rect rect) {
        return area(rect.left(), rect.top(), rect.width(), rect.height());
    }

    // Drawing

    @Override
    public final void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (!visible) {
            return;
        }
        tooltip = List.of();
        renderBackground(graphics, texture);
        renderContent(graphics, mouseX, mouseY, partialTick);
        for (var child : children) {
            child.widget.render(graphics, mouseX, mouseY, partialTick);
            if (tooltip.isEmpty() && child.widget instanceof ITooltip hovered && hovered.isTooltipAreaVisible()
                    && hovered.getTooltipArea().contains(mouseX, mouseY)) {
                setTooltip(hovered.getTooltipMessage(), hovered.getTooltipArea());
            }
        }
        renderForeground(graphics);
    }

    protected void renderBackground(GuiGraphics graphics, ResourceLocation texture) {
        graphics.blit(texture, x, y, 0, 0, width, height, 256, 256);
    }

    /** Draws what is between the background and the widgets. */
    protected void renderContent(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    /** Draws what is on top of the widgets. */
    protected void renderForeground(GuiGraphics graphics) {
    }

    final void renderText(GuiGraphics graphics, Component text, int left, int top) {
        WcwtTextRendering.drawString(graphics, Minecraft.getInstance().font, text, x + left, y + top,
                WcwtTextRendering.defaultTextColor(), false);
    }

    static void renderItem(GuiGraphics graphics, ItemStack stack, Rect2i area) {
        graphics.renderItem(stack, area.getX(), area.getY());
        graphics.renderItemDecorations(Minecraft.getInstance().font, stack, area.getX(), area.getY());
    }

    static void renderHovered(GuiGraphics graphics, Rect2i area, int mouseX, int mouseY) {
        if (area.contains(mouseX, mouseY)) {
            graphics.fill(area.getX(), area.getY(), area.getX() + area.getWidth(), area.getY() + area.getHeight(),
                    HOVERED_SLOT_COLOR);
        }
    }

    /** Looks like the highlight of the slots in AE2's screens. */
    static void renderSlotHighlight(GuiGraphics graphics, int x, int y) {
        graphics.hLine(x, x + 16, y - 1, 0xFFDAFFFF);
        graphics.hLine(x - 1, x + 16, y + 16, 0xFFDAFFFF);
        graphics.vLine(x - 1, y - 2, y + 16, 0xFFDAFFFF);
        graphics.vLine(x + 16, y - 2, y + 16, 0xFFDAFFFF);
        graphics.fillGradient(RenderType.guiOverlay(), x, y, x + 16, y + 16, 0x669CD3FF, 0x669CD3FF, 0);
    }

    /** Has to be set again in every frame. */
    final void setTooltip(List<Component> tooltip, Rect2i area) {
        this.tooltip = tooltip;
        tooltipArea = area;
    }

    static List<Component> describe(ItemStack stack) {
        return stack.isEmpty() ? List.of() : Screen.getTooltipFromItem(Minecraft.getInstance(), stack);
    }

    static List<Component> describe(AEKey key) {
        return describe(key.wrapForDisplayOrFilter());
    }

    @Override
    public final List<Component> getTooltipMessage() {
        return tooltip;
    }

    @Override
    public final Rect2i getTooltipArea() {
        return tooltipArea;
    }

    @Override
    public final boolean isTooltipAreaVisible() {
        return visible && !tooltip.isEmpty();
    }

    // Input

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return visible && clickChildren(mouseX, mouseY, button);
    }

    final boolean clickChildren(double mouseX, double mouseY, int button) {
        for (var child : children) {
            if (child.widget.mouseClicked(mouseX, mouseY, button)) {
                return true;
            }
        }
        return false;
    }

    static void playClick() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    @Override
    public final void setFocused(boolean focused) {
    }

    @Override
    public final boolean isFocused() {
        return false;
    }

    private static final class ReturnButton extends Button implements ITooltip {
        private static final float ICON_SIZE = 20.0F;

        private ReturnButton(int width, int height, Runnable onClose) {
            super(0, 0, width, height, Component.translatable("gui.wcwt.return"), button -> onClose.run(),
                    DEFAULT_NARRATION);
        }

        @Override
        public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            var pose = graphics.pose();
            pose.pushPose();
            pose.translate(getX(), getY(), 0);
            pose.scale(width / ICON_SIZE, height / ICON_SIZE, 1.0F);
            (isHovered() ? Icon.TAB_BUTTON_BACKGROUND_FOCUS : Icon.TAB_BUTTON_BACKGROUND).getBlitter().dest(0, 0)
                    .blit(graphics);
            Icon.BACK.getBlitter().dest(2, 1).blit(graphics);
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
}
