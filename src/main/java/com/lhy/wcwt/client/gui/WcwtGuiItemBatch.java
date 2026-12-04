package com.lhy.wcwt.client.gui;

import com.mojang.blaze3d.platform.Lighting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Draws flat item models whose vertices stay inside a normal 16-pixel GUI icon. */
public final class WcwtGuiItemBatch {
    private static final Direction[] DIRECTIONS = Direction.values();
    private final Map<BakedModel, Boolean> modelFits = new IdentityHashMap<>();
    private boolean pending;

    public boolean add(GuiGraphics graphics, ItemStack stack, int x, int y) {
        if (stack.hasFoil() || stack.is(Items.TRIDENT) || stack.is(Items.SPYGLASS)) {
            return false;
        }
        var minecraft = Minecraft.getInstance();
        var renderer = minecraft.getItemRenderer();
        var model = renderer.getModel(stack, minecraft.level, minecraft.player, 0);
        if (model.getClass() != SimpleBakedModel.class || model.isGui3d() || model.usesBlockLight()
                || !ItemTransform.NO_TRANSFORM.equals(model.getTransforms().getTransform(ItemDisplayContext.GUI))) {
            return false;
        }
        if (modelFits.size() >= 256) {
            modelFits.clear();
        }
        if (!modelFits.computeIfAbsent(model, WcwtGuiItemBatch::fitsIcon)) {
            return false;
        }

        if (!pending) {
            Lighting.setupForFlatItems();
            pending = true;
        }
        var pose = graphics.pose();
        pose.pushPose();
        try {
            // Match GuiGraphics.renderItem's pose, light and overlay for a flat GUI model.
            pose.translate(x + 8, y + 8, 150);
            pose.scale(16, -16, 16);
            renderer.render(stack, ItemDisplayContext.GUI, false, pose, graphics.bufferSource(),
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, model);
        } finally {
            pose.popPose();
        }
        return true;
    }

    public void flush(GuiGraphics graphics) {
        if (pending) {
            try {
                graphics.flush();
            } finally {
                pending = false;
                Lighting.setupFor3DItems();
            }
        }
    }

    private static boolean fitsIcon(BakedModel model) {
        var random = RandomSource.create(42L);
        for (var direction : DIRECTIONS) {
            if (!fitsIcon(model.getQuads(null, direction, random, ModelData.EMPTY, null))) {
                return false;
            }
        }
        return fitsIcon(model.getQuads(null, null, random, ModelData.EMPTY, null));
    }

    private static boolean fitsIcon(List<BakedQuad> quads) {
        for (var quad : quads) {
            int[] vertices = quad.getVertices();
            for (int i = IQuadTransformer.POSITION; i < vertices.length; i += IQuadTransformer.STRIDE) {
                float x = Float.intBitsToFloat(vertices[i]);
                float y = Float.intBitsToFloat(vertices[i + 1]);
                if (!(x >= 0 && x <= 1 && y >= 0 && y <= 1)) {
                    return false;
                }
            }
        }
        return true;
    }
}
