package com.lhy.wcwt.client.gui.panels;

import com.lhy.wcwt.client.gui.panels.ExtendedPanelLayout.Rect;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** The 3x3 upgrade cards in a network tool of AE2. */
public final class ToolboxPanel extends ExtendedUIPanel {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/extra_panels.png");

    private final Rect firstSlot;

    public ToolboxPanel() {
        this(ExtendedPanelLayout.load("wcwt_toolbox.json"));
    }

    private ToolboxPanel(ExtendedPanelLayout layout) {
        super(TEXTURE, 59, 66, layout.widget("return_button", new Rect(13, -5, 12, 12)));
        firstSlot = layout.slot("TOOLBOX", new Rect(8, 20, 0, 0));
    }

    public Rect firstSlot() {
        return firstSlot;
    }

    @Override
    protected void renderBackground(GuiGraphics graphics, ResourceLocation texture) {
        graphics.blit(texture, getX(), getY(), 69, 62, getWidth(), getHeight(), 128, 128);
    }
}
