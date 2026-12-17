package com.lhy.wcwt.client.gui.panels;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import com.lhy.wcwt.client.gui.GhostTarget;
import com.lhy.wcwt.client.gui.WcwtTextRendering;
import com.lhy.wcwt.client.gui.panels.ExtendedPanelLayout.Rect;
import com.lhy.wcwt.client.gui.widgets.IconButton;
import com.lhy.wcwt.client.gui.widgets.IconButton.Sprite;
import com.lhy.wcwt.menu.WcwtSlotSemantics;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.lhy.wcwt.network.CopyPatternPacket;
import com.lhy.wcwt.network.ReplacePatternPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Copies the selected pattern, and replaces an ingredient of all patterns in the terminal. */
final class PatternReplacement {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_states.png");
    private static final int BUTTON_TOP = 86;
    private static final int COPY_BUTTON_LEFT = 24;
    private static final int REPLACE_BUTTON_LEFT = 106;
    private static final int LABEL_TOP = 3;
    private static final float COPY_LABEL_SCALE = 0.8F;
    private static final int LABEL_COLOR = 0xFFFFFF;

    private final ExtendedUIPanel panel;
    private final WirelessComprehensiveWorkTerminalMenu menu;
    private final Rect copySlot;
    private final Rect replacedSlot;
    private final Rect replacementSlot;
    private final IconButton copyButton;
    private final IconButton replaceButton;
    private @Nullable AEKey replaced;
    /** Without one, the replaced ingredient is removed. */
    private @Nullable AEKey replacement;

    PatternReplacement(ExtendedUIPanel panel, WirelessComprehensiveWorkTerminalMenu menu, ExtendedPanelLayout layout) {
        this.panel = panel;
        this.menu = menu;
        copySlot = layout.slot("copy_pattern", new Rect(4, 86, 16, 16));
        replacedSlot = layout.slot("replace_input", new Rect(51, 86, 16, 16));
        replacementSlot = layout.slot("replace_output", new Rect(86, 86, 16, 16));
        copyButton = IconButton.of(new Sprite(TEXTURE, 192, 160, 224, 160, 17, 16),
                Component.translatable("gui.wcwt.advanced_coding.copy_pattern"),
                () -> PacketDistributor.sendToServer(new CopyPatternPacket()));
        replaceButton = IconButton.of(new Sprite(TEXTURE, 0, 192, 32, 192, 23, 16),
                Component.translatable("gui.wcwt.advanced_coding.replace"),
                () -> PacketDistributor.sendToServer(new ReplacePatternPacket(replaced, replacement)));
        panel.addChild(copyButton, COPY_BUTTON_LEFT, BUTTON_TOP);
        panel.addChild(replaceButton, REPLACE_BUTTON_LEFT, BUTTON_TOP);
    }

    Rect2i replacedArea() {
        return panel.area(replacedSlot);
    }

    Rect2i replacementArea() {
        return panel.area(replacementSlot);
    }

    List<GhostTarget> ghostTargets() {
        return List.of(new GhostTarget(replacedArea(), key -> replaced = key),
                new GhostTarget(replacementArea(), key -> replacement = key));
    }

    void render(GuiGraphics graphics, int mouseX, int mouseY) {
        var copyArea = panel.area(copySlot);
        ExtendedUIPanel.renderHovered(graphics, copyArea, mouseX, mouseY);
        ExtendedUIPanel.renderItem(graphics, menu.getSlots(WcwtSlotSemantics.COPY_PATTERN).getFirst().getItem(),
                copyArea);
        render(graphics, replaced, replacedArea(), mouseX, mouseY);
        render(graphics, replacement, replacementArea(), mouseX, mouseY);
    }

    private void render(GuiGraphics graphics, @Nullable AEKey key, Rect2i area, int mouseX, int mouseY) {
        ExtendedUIPanel.renderHovered(graphics, area, mouseX, mouseY);
        if (key != null) {
            graphics.renderItem(key.wrapForDisplayOrFilter(), area.getX(), area.getY());
            if (area.contains(mouseX, mouseY)) {
                panel.setTooltip(ExtendedUIPanel.describe(key), area);
            }
        }
    }

    void renderLabels(GuiGraphics graphics) {
        var font = Minecraft.getInstance().font;
        var copy = Component.translatable("gui.wcwt.advanced_coding.copy_label");
        float copyScale = WcwtTextRendering.scale(COPY_LABEL_SCALE);
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(copyButton.getX() + copyButton.getWidth() / 2.0F, labelTop(copyButton) + 3.5F, 0);
        pose.scale(copyScale, copyScale, 1.0F);
        graphics.drawString(font, copy, Math.round(-font.width(copy) / 2.0F), -3, LABEL_COLOR, false);
        pose.popPose();

        var replace = Component.translatable("gui.wcwt.advanced_coding.replace_label");
        float width = font.width(replace) * WcwtTextRendering.scale(1.0F);
        WcwtTextRendering.drawString(graphics, font, replace,
                replaceButton.getX() + Math.round((replaceButton.getWidth() - width) / 2.0F), labelTop(replaceButton),
                LABEL_COLOR, false);
    }

    private static int labelTop(IconButton button) {
        return button.getY() + LABEL_TOP + (button.isHoveredOrFocused() ? 1 : 0);
    }

    /** Takes the item on the cursor, or removes what is there. */
    boolean clicked(double mouseX, double mouseY, int button) {
        var key = button == 0 ? AEItemKey.of(menu.getCarried()) : null;
        if (replacedArea().contains((int) mouseX, (int) mouseY)) {
            replaced = key;
            return true;
        }
        if (replacementArea().contains((int) mouseX, (int) mouseY)) {
            replacement = key;
            return true;
        }
        return false;
    }
}
