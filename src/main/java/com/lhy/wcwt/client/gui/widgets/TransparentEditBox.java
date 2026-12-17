package com.lhy.wcwt.client.gui.widgets;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** A text field without a frame that draws nothing while it is hidden. */
public final class TransparentEditBox extends EditBox {
    public TransparentEditBox(Font font, int x, int y, int width, int height, Component message) {
        super(font, x, y, width, height, message);
        setBordered(false);
    }

    @Override
    public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        if (isVisible()) {
            super.renderWidget(guiGraphics, mouseX, mouseY, partialTick);
        }
    }
}
