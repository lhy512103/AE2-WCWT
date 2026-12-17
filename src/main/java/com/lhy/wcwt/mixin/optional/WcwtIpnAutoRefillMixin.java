package com.lhy.wcwt.mixin.optional;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

import java.util.List;

/**
 * Inventory Profiles Next looks through all slots of the menu once per slot and frame to find the hotbar. With as many
 * slots as this terminal has, that takes longer than drawing the whole screen. The answer cannot change in between.
 */
@Pseudo
@Mixin(targets = "org.anti_ad.mc.ipnext.event.autorefill.AutoRefillHandler", remap = false)
public abstract class WcwtIpnAutoRefillMixin {
    @WrapOperation(method = "getSlotLocations()Ljava/util/Map;", at = @At(value = "INVOKE",
            target = "Lorg/anti_ad/mc/ipnext/event/autorefill/AutoRefillHandler;getAllIds()Ljava/util/List;"))
    private List<?> wcwt$findHotbarOnce(@Coerce Object handler, Operation<List<?>> original,
            @Share("slots") LocalRef<List<?>> slots) {
        if (slots.get() == null) {
            slots.set(original.call(handler));
        }
        return slots.get();
    }
}
