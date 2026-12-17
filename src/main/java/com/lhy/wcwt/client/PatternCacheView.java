package com.lhy.wcwt.client;

import appeng.client.gui.widgets.Scrollbar;
import appeng.menu.SlotSemantics;
import com.lhy.wcwt.client.gui.panels.ExtendedPanelLayout.Rect;
import com.lhy.wcwt.menu.WcwtSlotSemantics;
import com.lhy.wcwt.network.PatternSelectionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/** The patterns that are kept in the terminal, and which of them is edited. The collapsed terminal does not show them. */
final class PatternCacheView extends TerminalSection {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_states.png");
    private static final int COLUMNS = 9;
    private static final int ROWS = 2;
    private static final int SCROLLBAR_WIDTH = 12;

    private final Scrollbar scrollbar;

    PatternCacheView(WirelessComprehensiveWorkTerminalScreen screen) {
        super(screen);
        scrollbar = screen.addScrollbar("caching_scrollbar");
    }

    private List<Slot> slots() {
        return menu.getSlots(WcwtSlotSemantics.WCWT_PATTERN_CACHE);
    }

    private Rect area() {
        return new Rect(176, screen.getYSize() - 143, COLUMNS * 18 + SCROLLBAR_WIDTH, ROWS * 18);
    }

    /** Has to be called once per frame. */
    void update() {
        boolean visible = !screen.isCollapsed();
        int hiddenRows = Math.max(0, Math.ceilDiv(slots().size(), COLUMNS) - ROWS);
        scrollbar.setRange(0, hiddenRows, 1);
        scrollbar.setVisible(visible && hiddenRows > 0);
        var area = area();
        placeRows(slots(), visible, area.left(), area.top(), COLUMNS, ROWS, scrollbar.getCurrentScroll());
    }

    boolean scrolled(double mouseX, double mouseY, double wheel) {
        return isOver(area(), mouseX, mouseY) && scroll(scrollbar, mouseX, mouseY, wheel);
    }

    /** Whether a panel edits the selected pattern. The patterns must not be taken then. */
    private boolean isLocked() {
        return switch (menu.getMenuHost().getCurrentExtendedUI()) {
            case ADVANCED_CODING, RESONATING_LIGHTNING_PATTERN_CODING -> true;
            default -> false;
        };
    }

    /** Selects the clicked pattern. */
    boolean clicked(double mouseX, double mouseY) {
        if (!isLocked()) {
            return false;
        }
        for (int i = 0; i < slots().size(); i++) {
            var slot = slots().get(i);
            if (isOver(new Rect(slot.x, slot.y, 16, 16), mouseX, mouseY)) {
                menu.selectPatternForAdvancedCoding(i);
                PacketDistributor.sendToServer(new PatternSelectionPacket(i));
                return true;
            }
        }
        return false;
    }

    /** Whether nothing may happen when this slot is clicked. */
    boolean isLocked(Slot slot) {
        return isLocked() && slots().contains(slot);
    }

    /** Marks the slot if its pattern is edited. */
    void renderSelection(GuiGraphics graphics, Slot slot) {
        if (isLocked() && slot.hasItem() && isSelected(slot)) {
            graphics.blit(TEXTURE, slot.x - 1, slot.y - 1, 32, 128, 18, 18, 256, 256);
        }
    }

    private boolean isSelected(Slot slot) {
        if (screen.isCollapsed()) {
            return menu.getSlotSemantic(slot) == SlotSemantics.ENCODED_PATTERN;
        }
        int selected = menu.getMenuHost().getSelectedPatternIndex();
        return selected >= 0 && selected < slots().size() && slots().get(selected) == slot;
    }
}
