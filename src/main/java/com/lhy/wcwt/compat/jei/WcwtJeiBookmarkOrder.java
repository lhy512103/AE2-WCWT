package com.lhy.wcwt.compat.jei;

import appeng.api.stacks.GenericStack;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.helpers.WcwtWirelessFeatures;
import com.lhy.wcwt.network.ModNetworking;
import com.lhy.wcwt.network.WcwtJeiBookmarkOrderPacket;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.forge.ForgeTypes;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.ScreenEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * 在 JEI 物品列表、书签栏或配方界面上用鼠标中键（选取方块键）点击材料时，打开 WCWT 的自动合成下单界面。
 *
 * <p>只使用 JEI 公开的运行时 API（各覆盖层的 {@code getIngredientUnderMouse}），通过 Forge 屏幕鼠标事件触发，
 * 不再依赖 JEI 内部输入处理类，JEI 内部重构时不会失效。</p>
 */
public final class WcwtJeiBookmarkOrder {
    private static final boolean DEBUG = Boolean.getBoolean("wcwt.debug.jeiBookmark");
    private static @Nullable IJeiRuntime runtime;

    private WcwtJeiBookmarkOrder() {
    }

    static void setRuntime(@Nullable IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
    }

    public static void onMouseButtonPre(ScreenEvent.MouseButtonPressed.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (runtime == null || minecraft.player == null || minecraft.options == null
                || !minecraft.options.keyPickItem.matchesMouse(event.getButton())) {
            return;
        }
        if (!WcwtWirelessFeatures.hasAnyTerminal(minecraft.player)) {
            return;
        }
        ITypedIngredient<?> ingredient = findIngredientUnderMouse(runtime).orElse(null);
        if (ingredient == null) {
            return;
        }
        GenericStack stack = WcwtRecipeTransferHandler.toGenericStackForBookmark(ingredient);
        if (stack == null || stack.what() == null) {
            return;
        }
        debug("JEI middle-click order stack={}", stack);
        ModNetworking.sendToServer(new WcwtJeiBookmarkOrderPacket(stack, WcwtJeiBookmarkOrderPacket.Action.OPEN_CRAFT));
        event.setCanceled(true);
    }

    private static Optional<ITypedIngredient<?>> findIngredientUnderMouse(IJeiRuntime jeiRuntime) {
        Optional<ITypedIngredient<?>> hovered = recipesGuiIngredient(jeiRuntime);
        if (hovered.isEmpty()) {
            hovered = jeiRuntime.getBookmarkOverlay().getIngredientUnderMouse();
        }
        if (hovered.isEmpty()) {
            hovered = jeiRuntime.getIngredientListOverlay().getIngredientUnderMouse();
        }
        return hovered;
    }

    private static Optional<ITypedIngredient<?>> recipesGuiIngredient(IJeiRuntime jeiRuntime) {
        var gui = jeiRuntime.getRecipesGui();
        var manager = jeiRuntime.getIngredientManager();
        Optional<ITypedIngredient<?>> item = gui.getIngredientUnderMouse(VanillaTypes.ITEM_STACK)
                .flatMap(stack -> manager.createTypedIngredient(VanillaTypes.ITEM_STACK, stack))
                .map(typed -> typed);
        if (item.isPresent()) {
            return item;
        }
        return gui.getIngredientUnderMouse(ForgeTypes.FLUID_STACK)
                .flatMap(stack -> manager.createTypedIngredient(ForgeTypes.FLUID_STACK, stack))
                .map(typed -> typed);
    }

    private static void debug(String message, Object... args) {
        if (DEBUG) {
            WcwtMod.LOGGER.info("WCWT JEI bookmark debug: " + message, args);
        }
    }
}
