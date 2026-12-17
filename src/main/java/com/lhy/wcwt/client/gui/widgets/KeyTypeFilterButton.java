package com.lhy.wcwt.client.gui.widgets;

import appeng.client.gui.widgets.ITooltip;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** Shows only the items, the fluids or everything else in the network. */
public final class KeyTypeFilterButton extends Button implements ITooltip {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/checkbox.png");
    private static final int SWITCH_WIDTH = 22;
    private static final int SWITCH_HEIGHT = 12;

    private final List<Component> checkedTooltip;
    private final List<Component> uncheckedTooltip;
    private boolean checked;

    /** @param name the last part of the translation keys */
    public KeyTypeFilterButton(String name, Runnable onPress) {
        super(0, 0, 18, 20, Component.empty(), button -> onPress.run(), DEFAULT_NARRATION);
        checkedTooltip = tooltip(name, "enabled");
        uncheckedTooltip = tooltip(name, "disabled");
    }

    private static List<Component> tooltip(String name, String state) {
        var key = "gui.wcwt.filter." + name + "." + state;
        return List.of(Component.translatable(key), Component.translatable(key + ".desc"));
    }

    public void setChecked(boolean checked) {
        this.checked = checked;
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.blit(TEXTURE, getX(), getY(), width, height,
                isHovered() ? SWITCH_WIDTH : 0, checked ? 40 : 28, SWITCH_WIDTH, SWITCH_HEIGHT, 64, 64);
    }

    @Override
    public List<Component> getTooltipMessage() {
        return checked ? checkedTooltip : uncheckedTooltip;
    }

    @Override
    public Rect2i getTooltipArea() {
        return new Rect2i(getX(), getY(), width, height);
    }

    @Override
    public boolean isTooltipAreaVisible() {
        return visible;
    }
}
