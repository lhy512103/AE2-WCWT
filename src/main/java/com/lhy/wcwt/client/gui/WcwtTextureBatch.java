package com.lhy.wcwt.client.gui;

import appeng.client.gui.Icon;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * Draws many parts of one texture with a single draw call. Only one batch can be open at a time, and nothing
 * else may be drawn until {@link #close()}.
 */
public final class WcwtTextureBatch implements AutoCloseable {
    private final float textureSize;
    private final Matrix4f matrix;
    private final BufferBuilder vertices;

    /** For a texture of 256x256 pixels. */
    public WcwtTextureBatch(GuiGraphics graphics, ResourceLocation texture) {
        this(graphics, texture, 256);
    }

    public WcwtTextureBatch(GuiGraphics graphics, ResourceLocation texture, int textureSize) {
        this.textureSize = textureSize;
        matrix = graphics.pose().last().pose();
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        vertices = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    public void add(Icon icon, int x, int y) {
        add(x, y, icon.width, icon.height, icon.x, icon.y, 1.0F);
    }

    public void add(int x, int y, int width, int height, int u, int v, float opacity) {
        float u0 = u / textureSize;
        float v0 = v / textureSize;
        float u1 = (u + width) / textureSize;
        float v1 = (v + height) / textureSize;
        vertices.addVertex(matrix, x, y, 0).setUv(u0, v0).setColor(1, 1, 1, opacity);
        vertices.addVertex(matrix, x, y + height, 0).setUv(u0, v1).setColor(1, 1, 1, opacity);
        vertices.addVertex(matrix, x + width, y + height, 0).setUv(u1, v1).setColor(1, 1, 1, opacity);
        vertices.addVertex(matrix, x + width, y, 0).setUv(u1, v0).setColor(1, 1, 1, opacity);
    }

    @Override
    public void close() {
        var mesh = vertices.build();
        if (mesh != null) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            BufferUploader.drawWithShader(mesh);
        }
    }
}
