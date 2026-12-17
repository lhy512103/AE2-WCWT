package com.lhy.wcwt.client.gui;

import appeng.api.stacks.AEKey;
import net.minecraft.client.renderer.Rect2i;

import java.util.function.Consumer;

/** A place on the screen where ingredients of recipe viewers can be dropped. */
public record GhostTarget(Rect2i area, Consumer<AEKey> acceptor) {
    public boolean contains(double mouseX, double mouseY) {
        return area.contains((int) mouseX, (int) mouseY);
    }
}
