package com.lhy.wcwt.client;

import net.minecraft.client.renderer.Rect2i;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Collects what sticks out of the terminal to the right, so that recipe viewers leave room for it. */
final class ExclusionZones {
    /** Recipe viewers have their own buttons above and below their item list, which are in nobody's way. */
    private static final int VIEWER_HEADER = 28;
    private static final int VIEWER_FOOTER = 28;
    /** Small things next to the terminal never take the last two columns from the item list. */
    private static final int VIEWER_MIN_WIDTH = 2 * 18 + 12;

    private final WirelessComprehensiveWorkTerminalScreen screen;
    private final List<Rect2i> zones = new ArrayList<>();

    ExclusionZones(WirelessComprehensiveWorkTerminalScreen screen) {
        this.screen = screen;
    }

    List<Rect2i> list() {
        return zones;
    }

    void addPanel(Rect2i onScreen) {
        add(onScreen.getX(), onScreen.getY(), onScreen.getWidth(), onScreen.getHeight(), 0, screen.height, screen.width);
    }

    void addSmall(int x, int y, int width, int height) {
        add(x, y, width, height, VIEWER_HEADER, screen.height - VIEWER_FOOTER, screen.width - VIEWER_MIN_WIDTH);
    }

    void addSmallInTerminal(@Nullable Rect2i inTerminal) {
        if (inTerminal != null) {
            addSmall(screen.getGuiLeft() + inTerminal.getX(), screen.getGuiTop() + inTerminal.getY(),
                    inTerminal.getWidth(), inTerminal.getHeight());
        }
    }

    private void add(int x, int y, int width, int height, int minY, int maxY, int maxX) {
        int left = Math.max(screen.getGuiLeft() + screen.getXSize(), x);
        int top = Math.max(minY, y);
        int right = Math.min(maxX, x + width);
        int bottom = Math.min(maxY, y + height);
        if (right > left && bottom > top) {
            zones.add(new Rect2i(left, top, right - left, bottom - top));
        }
    }
}
