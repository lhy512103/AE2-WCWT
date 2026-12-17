package com.lhy.wcwt.client.gui.panels;

import com.lhy.wcwt.client.gui.panels.ExtendedPanelLayout.Rect;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** A panel with nine rows of slots and a scrollbar. The terminal draws both. */
public class SlotGridPanel extends ExtendedUIPanel {
    public static final int VISIBLE_ROWS = 9;

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_curios.png");
    private static final int DEFAULT_COLUMNS = 6;

    private final Component title;
    private final Rect firstSlot;
    private final int columns;
    private final Rect scrollbar;

    protected SlotGridPanel(Component title, ExtendedPanelLayout layout, String slotId, String scrollbarId) {
        super(TEXTURE, 134, 186, layout.widget("return_button", new Rect(111, -8, 20, 20)));
        this.title = title;
        firstSlot = layout.slot(slotId, new Rect(4, 16, 0, 0));
        columns = layout.slotColumns(slotId, DEFAULT_COLUMNS);
        scrollbar = layout.widget(scrollbarId, new Rect(118, 15, 0, 160));
    }

    public static SlotGridPanel curios() {
        return new SlotGridPanel(Component.translatable("gui.wcwt.extended_ui.curios"),
                ExtendedPanelLayout.load("wcwt_curios.json"), "AE_CURIOS", "curios_scrollbar");
    }

    @Override
    protected void renderContent(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderText(graphics, title, 4, 3);
    }

    /** All of these are positions in the panel. */
    public final Rect firstSlot() {
        return firstSlot;
    }

    public final int columns() {
        return columns;
    }

    public final Rect scrollbar() {
        return scrollbar;
    }
}
