package com.lhy.wcwt.compat.jei;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.client.WirelessComprehensiveWorkTerminalScreen;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.forge.ForgeTypes;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.registration.IAdvancedRegistration;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.CraftingRecipe;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

@JeiPlugin
public class WcwtJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID =
            com.lhy.wcwt.util.ResourceLocationCompat.id(WcwtMod.MOD_ID, "jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(WirelessComprehensiveWorkTerminalScreen.class,
                new IGuiContainerHandler<>() {
                    @Override
                    public List<Rect2i> getGuiExtraAreas(WirelessComprehensiveWorkTerminalScreen screen) {
                        return screen.getExclusionZones();
                    }
                });
        registration.addGhostIngredientHandler(WirelessComprehensiveWorkTerminalScreen.class,
                new CellConfigGhostHandler());
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        WcwtJeiPullItemsButton.helper = registration.getTransferHelper();
        registration.addRecipeTransferHandler(
                new WcwtCraftingRecipeTransferHandler(registration.getTransferHelper()),
                mezz.jei.api.recipe.RecipeType.create("minecraft", "crafting", CraftingRecipe.class));
        registration.addUniversalRecipeTransferHandler(new WcwtRecipeTransferHandler(
                registration.getTransferHelper()));
    }

    @Override
    public void registerAdvanced(IAdvancedRegistration registration) {
        // 配方页额外按钮 API 自 JEI 15.38 起提供；更旧的 JEI 或 TMRV 等 API 实现没有该类时跳过，只是不显示锤子按钮。
        if (hasRecipeButtonApi()) {
            registration.addRecipeButtonFactory(new WcwtJeiPullItemsButton());
        }
    }

    private static boolean hasRecipeButtonApi() {
        try {
            Class.forName("mezz.jei.api.recipe.advanced.IRecipeButtonControllerFactory", false,
                    WcwtJeiPlugin.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        WcwtJeiBookmarkKeys.setRuntime(jeiRuntime);
        WcwtJeiBookmarkOrder.setRuntime(jeiRuntime);
    }

    @Override
    public void onRuntimeUnavailable() {
        WcwtJeiBookmarkKeys.setRuntime(null);
        WcwtJeiBookmarkOrder.setRuntime(null);
    }

    private static class CellConfigGhostHandler
            implements IGhostIngredientHandler<WirelessComprehensiveWorkTerminalScreen> {

        @Override
        public <I> List<Target<I>> getTargetsTyped(WirelessComprehensiveWorkTerminalScreen screen,
                                                   ITypedIngredient<I> ingredient,
                                                   boolean doStart) {
            // 把 JEI 的 ITypedIngredient 转换成 AEKey（同时支持物品/流体）。
            AEKey key = toAEKey(ingredient);
            if (key == null) {
                return List.of();
            }

            var targets = new ArrayList<Target<I>>();
            var drivePanel = screen.getDrivePanel();
            if (drivePanel != null && drivePanel.isDrawerInteractive()) {
                for (var drop : drivePanel.getConfigDropTargets()) {
                    int slotIdx = drop.slotIndex();
                    targets.add(new CellConfigTarget<>(drop.area(),
                            accepted -> drivePanel.setConfigSlotFromKey(slotIdx, key)));
                }
            }

            var panel = screen.getAdvancedCodingPanel();
            if (panel == null || !panel.isVisible()) {
                return targets;
            }
            targets.add(new CellConfigTarget<>(panel.getReplaceInputArea(),
                    accepted -> panel.setReplaceInputFromKey(key)));
            targets.add(new CellConfigTarget<>(panel.getReplaceOutputArea(),
                    accepted -> panel.setReplaceOutputFromKey(key)));

            int total = panel.getCellConfigRows() * panel.getCellConfigCols();
            int firstSlot = panel.getCellConfigScroll() * panel.getCellConfigCols();
            for (int i = 0; i < total; i++) {
                int slotIdx = firstSlot + i;
                var area = panel.getCellConfigSlotArea(slotIdx);
                targets.add(new CellConfigTarget<>(area,
                        accepted -> panel.setCellConfigSlotFromKey(slotIdx, key)));
            }
            return targets;
        }

        @Override
        public void onComplete() {
        }
    }

    @Nullable
    private static AEKey toAEKey(ITypedIngredient<?> ingredient) {
        return ingredient.getItemStack()
                .filter(stack -> !stack.isEmpty())
                .<AEKey>map(AEItemKey::of)
                .or(() -> ingredient.getIngredient(ForgeTypes.FLUID_STACK)
                        .filter(fluid -> !fluid.isEmpty())
                        .map(AEFluidKey::of))
                .orElse(null);
    }

    private record CellConfigTarget<I>(Rect2i area, java.util.function.Consumer<I> acceptor)
            implements IGhostIngredientHandler.Target<I> {
        @Override
        public Rect2i getArea() {
            return area;
        }

        @Override
        public void accept(I ingredient) {
            acceptor.accept(ingredient);
        }
    }
}

