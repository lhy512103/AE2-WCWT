package com.lhy.wcwt.client;

import appeng.menu.slot.AppEngSlot;
import com.lhy.wcwt.client.gui.panels.ExtendedPanelLayout.Rect;
import com.lhy.wcwt.menu.WcwtActivatableSlot;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.world.inventory.Slot;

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

    protected final boolean isOver(Rect rect, double mouseX, double mouseY) {
        return contains(rect, relativeX(mouseX), relativeY(mouseY));
    }

    static boolean contains(Rect rect, int x, int y) {
        return x >= rect.left() && x < rect.left() + rect.width()
                && y >= rect.top() && y < rect.top() + rect.height();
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
