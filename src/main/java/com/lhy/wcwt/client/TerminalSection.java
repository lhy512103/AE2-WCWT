package com.lhy.wcwt.client;

import appeng.client.Point;
import appeng.client.gui.widgets.Scrollbar;
import appeng.menu.SlotSemantic;
import appeng.menu.slot.AppEngSlot;
import com.lhy.wcwt.client.gui.panels.ExtendedPanelLayout.Rect;
import com.lhy.wcwt.menu.WcwtActivatableSlot;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;

/**
 * One part of the terminal screen.
 * Slots and rectangles are relative to the top left corner of the terminal, the mouse is not.
 */
abstract class TerminalSection {
    /** Far enough outside of every screen. */
    static final int HIDDEN = -9999;

    protected final WirelessComprehensiveWorkTerminalScreen screen;
    protected final WirelessComprehensiveWorkTerminalMenu menu;

    protected TerminalSection(WirelessComprehensiveWorkTerminalScreen screen) {
        this.screen = screen;
        this.menu = screen.getMenu();
    }

    protected static Font font() {
        return Minecraft.getInstance().font;
    }

    protected final int relativeX(double mouseX) {
        return (int) Math.round(mouseX - screen.getGuiLeft());
    }

    protected final int relativeY(double mouseY) {
        return (int) Math.round(mouseY - screen.getGuiTop());
    }

    /** Where the layout file puts a widget. */
    protected final Rect widget(String id, Rect fallback) {
        return screen.layout().widget(id, fallback, screen.getXSize(), screen.getYSize());
    }

    /** Where the layout file puts the first slot of a group. */
    protected final Rect slot(String id, Rect fallback) {
        return screen.layout().slot(id, fallback, screen.getXSize(), screen.getYSize());
    }

    /** The same for a layout from a resource pack that may lack the widget. */
    protected final Rect widget(String id, int left, int bottom, int width, int height) {
        return widget(id, new Rect(left, screen.getYSize() - bottom, width, height));
    }

    /** The same for a layout from a resource pack that may lack the slot. */
    protected final Rect slot(String id, int left, int bottom) {
        return slot(id, new Rect(left, screen.getYSize() - bottom, 18, 18));
    }

    protected final Rect2i onScreen(Rect rect, int margin) {
        return new Rect2i(screen.getGuiLeft() + rect.left() - margin, screen.getGuiTop() + rect.top() - margin,
                rect.width() + 2 * margin, rect.height() + 2 * margin);
    }

    /** The smallest area around all of the widgets that are visible, null if none is. */
    @Nullable
    static Rect2i onScreen(Collection<? extends AbstractWidget> widgets, int margin) {
        var visible = widgets.stream().filter(widget -> widget.visible).toList();
        if (visible.isEmpty()) {
            return null;
        }
        int left = visible.stream().mapToInt(AbstractWidget::getX).min().getAsInt();
        int top = visible.stream().mapToInt(AbstractWidget::getY).min().getAsInt();
        int right = visible.stream().mapToInt(AbstractWidget::getRight).max().getAsInt();
        int bottom = visible.stream().mapToInt(AbstractWidget::getBottom).max().getAsInt();
        return new Rect2i(left - margin, top - margin, right - left + 2 * margin, bottom - top + 2 * margin);
    }

    protected final void move(@Nullable AbstractWidget widget, int x, int y) {
        if (widget != null) {
            widget.setX(screen.getGuiLeft() + x);
            widget.setY(screen.getGuiTop() + y);
        }
    }

    static void setVisible(@Nullable AbstractWidget widget, boolean visible) {
        if (widget != null) {
            widget.visible = visible;
            widget.active = visible;
        }
    }

    /** Lets the scroll bar handle the mouse wheel anywhere in its area. */
    protected final boolean scroll(Scrollbar scrollbar, double mouseX, double mouseY, double wheel) {
        return wheel != 0 && scrollbar.isVisible()
                && scrollbar.onMouseWheel(new Point(relativeX(mouseX), relativeY(mouseY)), wheel);
    }

    protected final boolean isOver(Rect rect, double mouseX, double mouseY) {
        return contains(rect, relativeX(mouseX), relativeY(mouseY));
    }

    static boolean contains(Rect rect, int x, int y) {
        return x >= rect.left() && x < rect.left() + rect.width()
                && y >= rect.top() && y < rect.top() + rect.height();
    }

    /** Puts the slots in a grid, or hides them all. */
    protected final void place(SlotSemantic semantic, boolean visible, int x, int y, int columns) {
        var slots = menu.getSlots(semantic);
        for (int i = 0; i < slots.size(); i++) {
            if (visible) {
                show(slots.get(i), x + i % columns * 18, y + i / columns * 18);
            } else {
                hide(slots.get(i));
            }
        }
    }

    protected final void place(SlotSemantic semantic, boolean visible, Rect position) {
        place(semantic, visible, position.left(), position.top(), 1);
    }

    /** Shows a few rows of slots, and the others when they are scrolled to. */
    protected static void placeRows(List<Slot> slots, boolean visible, int x, int y, int columns, int rows, int scroll) {
        for (int i = 0; i < slots.size(); i++) {
            int row = i / columns - scroll;
            if (visible && row >= 0 && row < rows) {
                show(slots.get(i), x + i % columns * 18, y + row * 18);
            } else {
                hide(slots.get(i));
            }
        }
    }

    static void show(Slot slot, int x, int y) {
        setActive(slot, true);
        slot.x = x;
        slot.y = y;
    }

    static void hide(Slot slot) {
        setActive(slot, false);
        slot.x = HIDDEN;
        slot.y = HIDDEN;
    }

    static void setActive(Slot slot, boolean active) {
        if (slot instanceof AppEngSlot appEngSlot) {
            appEngSlot.setActive(active);
        } else if (slot instanceof WcwtActivatableSlot activatableSlot) {
            activatableSlot.setWcwtActive(active);
        }
    }
}
