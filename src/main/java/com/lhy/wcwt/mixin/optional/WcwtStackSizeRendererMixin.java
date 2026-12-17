package com.lhy.wcwt.mixin.optional;

import appeng.client.gui.me.common.StackSizeRenderer;
import com.lhy.wcwt.client.gui.WcwtSlotBatch;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderBuffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lets {@link WcwtSlotBatch} draw the amounts of all slots at once. */
@Mixin(value = StackSizeRenderer.class, remap = false)
public abstract class WcwtStackSizeRendererMixin {
    private static final String RENDER =
            "renderSizeLabel(Lorg/joml/Matrix4f;Lnet/minecraft/client/gui/Font;FFLjava/lang/String;Z)V";

    @WrapOperation(method = RENDER, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/RenderBuffers;bufferSource()Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;"))
    private static MultiBufferSource.BufferSource wcwt$collectLabel(RenderBuffers buffers,
            Operation<MultiBufferSource.BufferSource> original) {
        var batch = WcwtSlotBatch.labelBuffer();
        return batch != null ? batch : original.call(buffers);
    }

    @WrapOperation(method = RENDER, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;endBatch()V"))
    private static void wcwt$keepCollecting(MultiBufferSource.BufferSource buffer, Operation<Void> original) {
        if (buffer != WcwtSlotBatch.labelBuffer()) {
            original.call(buffer);
        }
    }
}
