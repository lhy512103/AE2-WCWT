package com.lhy.wcwt.client.gui;

import com.lhy.wcwt.WcwtMod;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.FastColor;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.ItemDecoratorHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws the items and amounts of many slots with a handful of draw calls instead of two or three per slot.
 * <p>
 * Slots are still rendered by AE2's and other mods' own code. It just receives this object in place of the screen's
 * graphics, which holds items and labels back until {@link #draw()}. Everything else is drawn right away and thus
 * before the items, so only slots that do not paint over their item may be rendered through it.
 */
public final class WcwtSlotBatch extends GuiGraphics {
    private static final Direction[] FACES = {Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH,
            Direction.WEST, Direction.EAST, null};

    @Nullable
    private static WcwtSlotBatch instance;
    private static boolean labelsSupported;
    @Nullable
    private static WcwtSlotBatch collecting;

    private record Item(ItemStack stack, BakedModel model, int x, int y, PoseStack.Pose pose,
                        @Nullable WcwtItemTints tints) {}

    private record Decoration(Font font, ItemStack stack, int x, int y, @Nullable String text, PoseStack.Pose pose) {}

    private final Minecraft minecraft;
    private final List<Item> blockLitItems = new ArrayList<>();
    private final List<Item> flatItems = new ArrayList<>();
    private final List<Item> customItems = new ArrayList<>();
    private final List<Decoration> decorations = new ArrayList<>();
    private final MultiBufferSource.BufferSource labels =
            MultiBufferSource.immediate(new ByteBufferBuilder(64 * 1024));
    private final RandomSource random = RandomSource.create();
    private boolean failed;

    private WcwtSlotBatch(Minecraft minecraft) {
        super(minecraft, minecraft.renderBuffers().bufferSource());
        this.minecraft = minecraft;
    }

    /** There is one batch because it owns native memory. Whoever collects into it must also draw it. */
    public static WcwtSlotBatch get() {
        if (instance == null) {
            instance = new WcwtSlotBatch(Minecraft.getInstance());
        }
        return instance;
    }

    /** Labels would end up below the items unless AE2 hands them over, see {@code WcwtStackSizeRendererMixin}. */
    public static boolean isSupported() {
        return labelsSupported;
    }

    /** Called for every amount AE2 draws. Returns the buffer to collect it in, or null to draw it as usual. */
    @Nullable
    public static MultiBufferSource.BufferSource labelBuffer() {
        labelsSupported = true;
        return collecting != null ? collecting.labels : null;
    }

    /** Runs {@code renderer} with this batch in place of {@code graphics}. */
    public void collect(GuiGraphics graphics, Runnable renderer) {
        var pose = pose();
        pose.pushPose();
        copyPose(graphics.pose().last(), pose);
        var outer = collecting;
        collecting = this;
        try {
            renderer.run();
        } finally {
            collecting = outer;
            pose.popPose();
        }
    }

    @Override
    public void renderItem(ItemStack stack, int x, int y) {
        renderItem(stack, x, y, null);
    }

    /** @param tints replaces the game's lookup of tint colors if not null */
    public void renderItem(ItemStack stack, int x, int y, @Nullable WcwtItemTints tints) {
        if (stack.isEmpty()) {
            return;
        }
        var model = minecraft.getItemRenderer().getModel(stack, minecraft.level, minecraft.player, 0);
        var group = model.isCustomRenderer() ? customItems : model.usesBlockLight() ? blockLitItems : flatItems;
        group.add(new Item(stack, model, x, y, pose().last().copy(), tints));
    }

    @Override
    public void renderItemDecorations(Font font, ItemStack stack, int x, int y, @Nullable String text) {
        if (!stack.isEmpty() && hasDecorations(stack, text)) {
            decorations.add(new Decoration(font, stack, x, y, text, pose().last().copy()));
        }
    }

    private boolean hasDecorations(ItemStack stack, @Nullable String text) {
        return (text == null ? stack.getCount() != 1 : !text.isEmpty())
                || stack.isBarVisible()
                || minecraft.player != null && minecraft.player.getCooldowns().isOnCooldown(stack.getItem())
                // There is no other way to ask for the handler without decorators.
                || ItemDecoratorHandler.of(stack) != ItemDecoratorHandler.of(ItemStack.EMPTY);
    }

    /** Draws everything collected so far. */
    public void draw() {
        if (!blockLitItems.isEmpty()) {
            drawItems(blockLitItems);
        }
        if (!flatItems.isEmpty()) {
            Lighting.setupForFlatItems();
            try {
                drawItems(flatItems);
            } finally {
                Lighting.setupFor3DItems();
            }
        }
        for (var item : customItems) {
            // Their renderers may draw on their own, so they do not share a buffer with anything else.
            withPose(item.pose, item.stack, () -> super.renderItem(item.stack, item.x, item.y));
        }
        customItems.clear();
        for (var decoration : decorations) {
            withPose(decoration.pose, decoration.stack, () -> super.renderItemDecorations(decoration.font,
                    decoration.stack, decoration.x, decoration.y, decoration.text));
        }
        decorations.clear();
        labels.endBatch();
    }

    private void drawItems(List<Item> items) {
        for (var item : items) {
            withPose(item.pose, item.stack, () -> {
                // The same steps as GuiGraphics.renderItem, except that it draws each item on its own.
                var pose = pose();
                pose.translate(item.x + 8, item.y + 8, 150);
                pose.scale(16, -16, 16);
                if (item.tints != null) {
                    drawTinted(item.stack, item.model, pose, item.tints);
                } else {
                    minecraft.getItemRenderer().render(item.stack, ItemDisplayContext.GUI, false, pose,
                            bufferSource(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, item.model);
                }
            });
        }
        items.clear();
        flush();
    }

    /** ItemRenderer.render for a baked model in a GUI, with another source of tint colors. */
    private void drawTinted(ItemStack stack, BakedModel model, PoseStack pose, WcwtItemTints tints) {
        model = ClientHooks.handleCameraTransforms(pose, model, ItemDisplayContext.GUI, false);
        pose.translate(-0.5F, -0.5F, -0.5F);
        for (var pass : model.getRenderPasses(stack, true)) {
            for (var type : pass.getRenderTypes(stack, true)) {
                var vertices = ItemRenderer.getFoilBufferDirect(bufferSource(), type, true, stack.hasFoil());
                for (var face : FACES) {
                    random.setSeed(42L);
                    for (var quad : pass.getQuads(null, face, random)) {
                        int color = quad.isTinted() ? tints.get(stack, quad.getTintIndex()) : -1;
                        vertices.putBulkData(pose.last(), quad, FastColor.ARGB32.red(color) / 255.0F,
                                FastColor.ARGB32.green(color) / 255.0F, FastColor.ARGB32.blue(color) / 255.0F,
                                FastColor.ARGB32.alpha(color) / 255.0F, LightTexture.FULL_BRIGHT,
                                OverlayTexture.NO_OVERLAY, true);
                    }
                }
            }
        }
    }

    private void withPose(PoseStack.Pose source, ItemStack stack, Runnable renderer) {
        var pose = pose();
        pose.pushPose();
        copyPose(source, pose);
        try {
            renderer.run();
        } catch (RuntimeException e) {
            // AE2 keeps its terminals open when an item cannot be drawn.
            if (!failed) {
                failed = true;
                WcwtMod.LOGGER.warn("Failed to draw {} in the terminal. Further failures are not logged.", stack, e);
            }
        } finally {
            pose.popPose();
        }
    }

    private static void copyPose(PoseStack.Pose source, PoseStack target) {
        target.last().pose().set(source.pose());
        target.last().normal().set(source.normal());
    }
}
