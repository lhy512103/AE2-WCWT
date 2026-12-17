package com.lhy.wcwt.client;

import appeng.client.Point;
import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.ICompositeWidget;
import appeng.client.gui.Tooltip;
import appeng.client.gui.WidgetContainer;
import appeng.menu.SlotSemantics;
import com.lhy.wcwt.client.gui.widgets.ViewCellsToggleButton;
import com.lhy.wcwt.config.WcwtClientConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** The view cells of the terminal. They sit next to the upgrade cards, are drawn last and can be hidden. */
final class ViewCellsPanel implements Renderable {
    private static final String ID = "viewCells";

    private final WirelessComprehensiveWorkTerminalScreen screen;
    private final ViewCellsToggleButton button;
    private boolean shown = WcwtClientConfig.lastViewCellsPanelVisible();
    private @Nullable Hideable widget;

    ViewCellsPanel(WirelessComprehensiveWorkTerminalScreen screen) {
        this.screen = screen;
        this.button = new ViewCellsToggleButton(() -> shown, pressed -> toggle());
    }

    ViewCellsToggleButton button() {
        return button;
    }

    /** Takes over the panel that AE2 added to the screen. Has to come after all other widgets were added. */
    void takeOver(WidgetContainer widgets) {
        var composites = WidgetLookup.composites(widgets);
        var original = composites.get(ID);
        if (original != null) {
            widget = new Hideable(original, () -> shown);
            composites.remove(ID);
            composites.put(ID, widget);
        }
        button.visible = widget != null;
        button.active = widget != null;
    }

    void copyFrom(ViewCellsPanel previous) {
        shown = previous.shown;
    }

    private void toggle() {
        WirelessComprehensiveWorkTerminalScreen.playClick();
        shown = !shown;
        WcwtClientConfig.setLastViewCellsPanelVisible(shown);
        updateSlots();
    }

    void updateSlots() {
        for (var slot : screen.getMenu().getSlots(SlotSemantics.VIEW_CELL)) {
            if (shown) {
                // AE2 moves the slots to where its panel is.
                TerminalSection.setActive(slot, true);
            } else {
                TerminalSection.hide(slot);
            }
        }
        button.setMessage(Component.translatable(shown ? "gui.wcwt.view_cells.visible" : "gui.wcwt.view_cells.hidden"));
    }

    /** The area relative to the terminal, or null while the panel is hidden. */
    @Nullable
    Rect2i bounds() {
        return widget != null && widget.isVisible() ? widget.getBounds() : null;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (widget == null || !widget.isVisible()) {
            return;
        }
        int left = screen.getGuiLeft();
        int top = screen.getGuiTop();
        widget.draw(graphics, new Rect2i(left, top, screen.getXSize(), screen.getYSize()),
                new Point(mouseX - left, mouseY - top));
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(left, top, 0);
        try {
            for (Slot slot : screen.getMenu().getSlots(SlotSemantics.VIEW_CELL)) {
                if (!slot.isActive()) {
                    continue;
                }
                screen.renderSlot(graphics, slot);
                if (screen.isMouseOver(slot, mouseX, mouseY)) {
                    screen.renderSlotHighlight(graphics, slot, mouseX, mouseY, partialTick);
                }
            }
        } finally {
            pose.popPose();
        }
    }

    /** Passes everything on to the panel of AE2 while it is shown. Drawing is left to {@link #render}. */
    private static final class Hideable implements ICompositeWidget {
        private final ICompositeWidget delegate;
        private final BooleanSupplier visible;

        private Hideable(ICompositeWidget delegate, BooleanSupplier visible) {
            this.delegate = delegate;
            this.visible = visible;
        }

        @Override
        public boolean isVisible() {
            return visible.getAsBoolean() && delegate.isVisible();
        }

        @Override
        public void setPosition(Point position) {
            delegate.setPosition(position);
        }

        @Override
        public void setSize(int width, int height) {
            delegate.setSize(width, height);
        }

        @Override
        public Rect2i getBounds() {
            return isVisible() ? delegate.getBounds() : new Rect2i(0, 0, 0, 0);
        }

        @Override
        public void addExclusionZones(List<Rect2i> exclusionZones, Rect2i screenBounds) {
            if (isVisible()) {
                delegate.addExclusionZones(exclusionZones, screenBounds);
            }
        }

        @Override
        public void populateScreen(Consumer<AbstractWidget> addWidget, Rect2i bounds, AEBaseScreen<?> screen) {
            delegate.populateScreen(addWidget, bounds, screen);
        }

        @Override
        public void tick() {
            if (isVisible()) {
                delegate.tick();
            }
        }

        @Override
        public void updateBeforeRender() {
            if (isVisible()) {
                delegate.updateBeforeRender();
            }
        }

        @Override
        public void drawBackgroundLayer(GuiGraphics guiGraphics, Rect2i bounds, Point mouse) {
        }

        private void draw(GuiGraphics guiGraphics, Rect2i bounds, Point mouse) {
            if (isVisible()) {
                delegate.drawBackgroundLayer(guiGraphics, bounds, mouse);
                delegate.drawForegroundLayer(guiGraphics, bounds, mouse);
            }
        }

        @Override
        public void drawForegroundLayer(GuiGraphics guiGraphics, Rect2i bounds, Point mouse) {
        }

        @Override
        public boolean onMouseDown(Point mousePos, int button) {
            return isVisible() && delegate.onMouseDown(mousePos, button);
        }

        @Override
        public boolean wantsAllMouseDownEvents() {
            return isVisible() && delegate.wantsAllMouseDownEvents();
        }

        @Override
        public boolean onMouseUp(Point mousePos, int button) {
            return isVisible() && delegate.onMouseUp(mousePos, button);
        }

        @Override
        public boolean wantsAllMouseUpEvents() {
            return isVisible() && delegate.wantsAllMouseUpEvents();
        }

        @Override
        public boolean onMouseDrag(Point mousePos, int button) {
            return isVisible() && delegate.onMouseDrag(mousePos, button);
        }

        @Override
        public boolean onMouseWheel(Point mousePos, double delta) {
            return isVisible() && delegate.onMouseWheel(mousePos, delta);
        }

        @Override
        public boolean wantsAllMouseWheelEvents() {
            return isVisible() && delegate.wantsAllMouseWheelEvents();
        }

        @Override
        public @Nullable Tooltip getTooltip(int mouseX, int mouseY) {
            return isVisible() ? delegate.getTooltip(mouseX, mouseY) : null;
        }
    }
}
