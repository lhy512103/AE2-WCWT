package com.lhy.wcwt.client.gui.widgets;

import appeng.api.config.ActionItems;
import appeng.client.gui.Icon;
import appeng.client.gui.widgets.ActionButton;
import com.lhy.wcwt.compat.plus.PlusPresence;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The button that encodes a pattern. With Shift it takes the last pattern back if ExtendedAE Plus is installed. */
public final class EncodePatternButton extends ActionButton {
    public EncodePatternButton(Runnable onPress) {
        super(ActionItems.ENCODE, onPress);
    }

    @Override
    public List<Component> getTooltipMessage() {
        if (PlusPresence.available() && Screen.hasShiftDown()) {
            return List.of(Component.translatable("extendedae_plus.button.return_last_pattern"));
        }
        return super.getTooltipMessage();
    }

    @Override
    public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partial) {
        if (!PlusPresence.available() || !Screen.hasShiftDown()) {
            super.renderWidget(guiGraphics, mouseX, mouseY, partial);
            return;
        }
        if (!this.visible) {
            return;
        }
        var icon = this.getIcon();
        int yOffset = isHovered() ? 1 : 0;
        if (!isDisableBackground()) {
            Icon bgIcon = isHovered() ? Icon.TOOLBAR_BUTTON_BACKGROUND_HOVER
                    : isFocused() ? Icon.TOOLBAR_BUTTON_BACKGROUND_FOCUS : Icon.TOOLBAR_BUTTON_BACKGROUND;
            bgIcon.getBlitter()
                    .dest(getX() - 1, getY() + yOffset, 18, 20)
                    .zOffset(2)
                    .blit(guiGraphics);
        }
        if (icon != null) {
            PoseStack pose = guiGraphics.pose();
            pose.pushPose();
            pose.translate(getX() + 8, getY() + 1 + yOffset + 8, 3);
            pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
            pose.translate(-8, -8, 0);
            icon.getBlitter().dest(0, 0).zOffset(3).blit(guiGraphics);
            pose.popPose();
        }
    }
}
