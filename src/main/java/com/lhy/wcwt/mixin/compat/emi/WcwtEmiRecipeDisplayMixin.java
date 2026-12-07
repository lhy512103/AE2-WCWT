package com.lhy.wcwt.mixin.compat.emi;

import com.lhy.wcwt.compat.emi.WcwtEmiPullItemsWidget;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.widget.WidgetHolder;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * EMI 没有给配方页加按钮的公开 API（配方装饰器默认只在开发模式下生效），这里在配方控件组建好后追加锤子按钮。
 * 只用 EMI 公开的 {@link WidgetHolder} 接口，不使用反射；EMI 改动该方法时 require = 0 仅让按钮消失。
 */
@Pseudo
@Mixin(targets = "dev.emi.emi.screen.RecipeDisplay", remap = false)
public abstract class WcwtEmiRecipeDisplayMixin {
    @Shadow
    @Final
    public EmiRecipe recipe;

    @Inject(method = "getWidgets", at = @At("RETURN"), require = 0)
    private void wcwt$addPullItemsButton(int x, int y, int availableWidth, int availableHeight,
                                         CallbackInfoReturnable<Object> cir) {
        if (recipe == null || !(cir.getReturnValue() instanceof WidgetHolder holder)) {
            return;
        }
        var widget = WcwtEmiPullItemsWidget.create(recipe);
        if (widget != null) {
            holder.add(widget);
        }
    }
}
