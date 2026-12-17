package com.lhy.wcwt.client.gui.panels;

import com.lhy.wcwt.client.gui.panels.ExtendedPanelLayout.Rect;
import net.minecraft.network.chat.Component;

public final class ToolkitPanel extends SlotGridPanel {
    private final Rect memoryButton;

    public ToolkitPanel() {
        this(ExtendedPanelLayout.load("wcwt_toolkit.json"));
    }

    private ToolkitPanel(ExtendedPanelLayout layout) {
        super(Component.translatable("gui.wcwt.extended_ui.toolkit"), layout, "WCWT_TOOLKIT", "toolkit_scrollbar");
        memoryButton = layout.widget("toolkit_memory", new Rect(110, 2, 12, 12));
    }

    public Rect memoryButton() {
        return memoryButton;
    }
}
