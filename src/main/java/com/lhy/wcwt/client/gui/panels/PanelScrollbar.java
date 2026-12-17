package com.lhy.wcwt.client.gui.panels;

import appeng.client.Point;
import appeng.client.gui.widgets.Scrollbar;
import net.minecraft.client.gui.GuiGraphics;

/** A scrollbar that is placed by a panel instead of an AE2 screen. All positions are those of the window. */
final class PanelScrollbar extends Scrollbar {
    PanelScrollbar(int height) {
        super(SMALL);
        setHeight(height);
        setCaptureMouseWheel(false);
    }

    void place(int x, int y) {
        setPosition(new Point(x, y));
    }

    void render(GuiGraphics graphics, int mouseX, int mouseY) {
        drawForegroundLayer(graphics, getBounds(), new Point(mouseX, mouseY));
    }

    boolean clicked(double mouseX, double mouseY, int button) {
        return getBounds().contains((int) mouseX, (int) mouseY) && onMouseDown(point(mouseX, mouseY), button);
    }

    void released(double mouseX, double mouseY, int button) {
        onMouseUp(point(mouseX, mouseY), button);
    }

    boolean dragged(double mouseX, double mouseY, int button) {
        return onMouseDrag(point(mouseX, mouseY), button);
    }

    void scrolled(double mouseX, double mouseY, double wheel) {
        onMouseWheel(point(mouseX, mouseY), wheel);
    }

    private static Point point(double x, double y) {
        return new Point((int) x, (int) y);
    }
}
