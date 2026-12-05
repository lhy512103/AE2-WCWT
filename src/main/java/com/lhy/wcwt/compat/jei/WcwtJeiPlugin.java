package com.lhy.wcwt.compat.jei;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.client.WirelessComprehensiveWorkTerminalScreen;
import com.lhy.wcwt.compat.WcwtOptionalFeatureGates;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.gui.handlers.IGuiProperties;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.registration.IAdvancedRegistration;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

@JeiPlugin
public class WcwtJeiPlugin implements IModPlugin {
    private static final Identifier UID =
            Identifier.fromNamespaceAndPath(WcwtMod.MOD_ID, "jei_plugin");

    @Override
    public Identifier getPluginUid() {
        return UID;
    }

    @Override
    public void registerAdvanced(IAdvancedRegistration registration) {
        registration.addRecipeButtonFactory(new WcwtJeiPullItemsButton());
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiScreenHandler(WirelessComprehensiveWorkTerminalScreen.class, screen -> {
            if (screen.width <= 1 || screen.height <= 1) {
                return null;
            }
            var bounds = screen.getJeiGuiBounds();
            var window = net.minecraft.client.Minecraft.getInstance().getWindow();
            return new IGuiProperties() {
                @Override
                public Class<? extends net.minecraft.client.gui.screens.Screen> screenClass() {
                    return WirelessComprehensiveWorkTerminalScreen.class;
                }

                @Override
                public int guiLeft() {
                    return bounds.getX();
                }

                @Override
                public int guiTop() {
                    return bounds.getY();
                }

                @Override
                public int guiXSize() {
                    return bounds.getWidth();
                }

                @Override
                public int guiYSize() {
                    return bounds.getHeight();
                }

                @Override
                public int screenWidth() {
                    return window.getGuiScaledWidth();
                }

                @Override
                public int screenHeight() {
                    return window.getGuiScaledHeight();
                }
            };
        });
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
                RecipeTypes.CRAFTING);
        registration.addUniversalRecipeTransferHandler(new WcwtRecipeTransferHandler(
                registration.getTransferHelper()));
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        WcwtJeiBookmarkKeys.setRuntime(jeiRuntime);
        var hiddenStacks = WcwtOptionalFeatureGates.hiddenUpgradeCardStacks();
        if (hiddenStacks.isEmpty()) {
            return;
        }
        jeiRuntime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, hiddenStacks);
        var recipeManager = jeiRuntime.getRecipeManager();
        var focusFactory = jeiRuntime.getJeiHelpers().getFocusFactory();
        for (ItemStack stack : hiddenStacks) {
            var focus = focusFactory.createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, stack);
            var recipes = recipeManager.createRecipeLookup(RecipeTypes.CRAFTING)
                    .limitFocus(List.of(focus))
                    .includeHidden()
                    .get()
                    .toList();
            if (!recipes.isEmpty()) {
                recipeManager.hideRecipes(RecipeTypes.CRAFTING, recipes);
            }
        }
    }

    @Override
    public void onRuntimeUnavailable() {
        WcwtJeiBookmarkKeys.setRuntime(null);
    }

    private static class CellConfigGhostHandler
            implements IGhostIngredientHandler<WirelessComprehensiveWorkTerminalScreen> {

        @Override
        public <I> List<Target<I>> getTargetsTyped(WirelessComprehensiveWorkTerminalScreen screen,
                                                   ITypedIngredient<I> ingredient,
                                                   boolean doStart) {
            AEKey key = toAEKey(ingredient);
            if (key == null) {
                return List.of();
            }

            var targets = new ArrayList<Target<I>>();
            var panel = screen.getAdvancedCodingPanel();
            if (panel != null && panel.isVisible()) {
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
            }

            var drivePanel = screen.getDrivePanel();
            if (drivePanel != null && drivePanel.isDrawerInteractive()) {
                for (var drop : drivePanel.getConfigDropTargets()) {
                    int slotIdx = drop.slotIndex();
                    targets.add(new CellConfigTarget<>(drop.area(),
                            accepted -> drivePanel.setConfigSlotFromKey(slotIdx, key)));
                }
            }
            return targets;
        }

        @Override
        public void onComplete() {
        }
    }

    @Nullable
    private static AEKey toAEKey(ITypedIngredient<?> ingredient) {
        // Reuse the recipe-transfer conversion path so JEI-registered special
        // ingredients (for example Lightning Tech lightning and Mekanism
        // chemicals) are converted to their AE2 keys as well.
        GenericStack converted = WcwtRecipeTransferHandler.toGenericStack(ingredient);
        if (converted != null) {
            return converted.what();
        }

        Object raw = ingredient.getIngredient();
        if (raw instanceof net.minecraft.world.item.ItemStack stack && !stack.isEmpty()) {
            return AEItemKey.of(stack);
        }
        if (raw instanceof FluidStack fluid && !fluid.isEmpty()) {
            return AEFluidKey.of(fluid);
        }
        if (raw instanceof SizedFluidIngredient sized) {
            for (var holder : sized.ingredient().fluids()) {
                var fs = new FluidStack(holder.value(), sized.amount());
                if (!fs.isEmpty()) return AEFluidKey.of(fs);
            }
        }
        return null;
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
