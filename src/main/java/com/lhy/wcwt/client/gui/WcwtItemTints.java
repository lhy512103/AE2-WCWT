package com.lhy.wcwt.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Remembers the tint colors of item stacks for the current game tick. Storage cells read their whole contents to
 * choose the color of their LED, and the game asks for it again for every tinted face in every frame.
 */
public final class WcwtItemTints {
    private static final int CACHED_LAYERS = 8;

    private static final class Colors {
        private final int[] values = new int[CACHED_LAYERS];
        private int known;
    }

    private final Map<ItemStack, Colors> colors = new IdentityHashMap<>();
    private long tick = Long.MIN_VALUE;

    public int get(ItemStack stack, int layer) {
        var minecraft = Minecraft.getInstance();
        long now = minecraft.level != null ? minecraft.level.getGameTime() : 0;
        if (now != tick) {
            tick = now;
            colors.clear();
        }
        if (layer < 0 || layer >= CACHED_LAYERS) {
            return minecraft.getItemColors().getColor(stack, layer);
        }
        var cached = colors.computeIfAbsent(stack, key -> new Colors());
        if ((cached.known & 1 << layer) == 0) {
            cached.known |= 1 << layer;
            cached.values[layer] = minecraft.getItemColors().getColor(stack, layer);
        }
        return cached.values[layer];
    }
}
