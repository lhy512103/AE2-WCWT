package com.lhy.wcwt.gametest.mixin;

import com.lhy.wcwt.gametest.client.DrawCalls;
import com.mojang.blaze3d.vertex.VertexBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VertexBuffer.class)
abstract class VertexBufferMixin {
    @Inject(method = "draw", at = @At("HEAD"))
    private void wcwtGametest$count(CallbackInfo ci) {
        DrawCalls.count();
    }
}
