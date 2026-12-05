package com.lhy.wcwt.compat.jei;

import com.lhy.wcwt.client.gui.WcwtPracticeRecipeView;
import com.lhy.wcwt.compat.reflect.WcwtReflect;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.common.util.ImmutableRect2i;
import mezz.jei.gui.elements.IconButton;
import mezz.jei.gui.input.GuiTextFieldFilter;
import mezz.jei.gui.overlay.IngredientListOverlay;
import mezz.jei.gui.overlay.ingredients.IngredientGridWithNavigation;
import mezz.jei.gui.overlay.ingredients.IngredientListSlot;
import mezz.jei.gui.recipes.RecipeGuiTab;
import mezz.jei.gui.recipes.IRecipeGuiLogic;
import mezz.jei.gui.recipes.IRecipeLayoutWithButtons;
import mezz.jei.gui.recipes.RecipeGuiLayouts;
import mezz.jei.gui.recipes.RecipesGui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class WcwtJeiPractice {
    private WcwtJeiPractice() {}

    public static void openRecipes(Item result) {
        var runtime = WcwtJeiBookmarkKeys.runtime();
        if (runtime != null) {
            var focus = runtime.getJeiHelpers().getFocusFactory().createFocus(
                    RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, new ItemStack(result));
            runtime.getRecipesGui().show(focus);
        }
    }

    @Nullable
    public static WcwtPracticeRecipeView.Search search(Item ingredient) {
        var runtime = WcwtJeiBookmarkKeys.runtime();
        if (runtime == null || !(runtime.getIngredientListOverlay() instanceof IngredientListOverlay overlay)
                || !WcwtReflect.findDeclaredMethod(IngredientListOverlay.class, "isSearchDisplayed")
                        .flatMap(method -> WcwtReflect.invoke(overlay, method)).map(Boolean.TRUE::equals)
                        .orElse(false)) {
            return null;
        }
        var searchBox = WcwtReflect.findDeclaredField(IngredientListOverlay.class, "searchField")
                .flatMap(field -> WcwtReflect.readField(overlay, field))
                .filter(GuiTextFieldFilter.class::isInstance).map(GuiTextFieldFilter.class::cast).orElse(null);
        if (searchBox == null || searchBox.getWidth() <= 0) {
            return null;
        }
        var field = rect(searchBox.getArea());
        var contents = WcwtReflect.findDeclaredField(IngredientListOverlay.class, "contents")
                .flatMap(member -> WcwtReflect.readField(overlay, member)).orElse(null);
        Rect2i results = contents instanceof IngredientGridWithNavigation navigation
                ? navigation.getSlots().filter(slot -> slot.getOptionalElement().stream()
                        .anyMatch(element -> element.getTypedIngredient().getIngredient() instanceof ItemStack stack
                                && stack.is(ingredient))).findFirst().map(IngredientListSlot::getRenderArea)
                        .map(WcwtJeiPractice::rect).orElse(null)
                : null;
        return new WcwtPracticeRecipeView.Search(runtime.getIngredientFilter().getFilterText(), field,
                overlay.isListDisplayed() ? results : null);
    }

    @Nullable
    public static WcwtPracticeRecipeView.Page page(Screen screen, Identifier id) {
        if (!(screen instanceof RecipesGui gui)) {
            return null;
        }
        var logic = WcwtReflect.findDeclaredField(RecipesGui.class, "logic")
                .flatMap(field -> WcwtReflect.readField(gui, field))
                .filter(IRecipeGuiLogic.class::isInstance).map(IRecipeGuiLogic.class::cast).orElse(null);
        if (logic == null) {
            return null;
        }
        var bounds = rect(gui.getArea());
        var category = logic.getSelectedRecipeCategory();
        boolean smelting = category != null && category.getRecipeType().equals(RecipeTypes.SMELTING);
        Rect2i transfer = smelting ? transferButton(gui.getRecipeLayouts(), bounds, id) : null;
        var nextPage = smelting && transfer == null && logic.hasMultiplePages()
                ? WcwtReflect.findDeclaredField(RecipesGui.class, "nextPage").flatMap(field -> WcwtReflect.readField(gui, field))
                        .filter(IconButton.class::isInstance).map(IconButton.class::cast)
                        .filter(IconButton::isVisible).map(button -> rect(button.getArea())).orElse(null)
                : null;
        return new WcwtPracticeRecipeView.Page(bounds, smelting, smelting ? null : smeltingTab(gui, logic), transfer, nextPage);
    }

    @Nullable
    private static Rect2i transferButton(RecipeGuiLayouts layouts, Rect2i bounds, Identifier id) {
        var entries = WcwtReflect.findDeclaredField(RecipeGuiLayouts.class, "recipeLayoutsWithButtons")
                .flatMap(field -> WcwtReflect.readField(layouts, field)).orElse(null);
        if (entries instanceof List<?> list) {
            for (var entry : list) {
                if (!(entry instanceof IRecipeLayoutWithButtons<?> row)) {
                    continue;
                }
                var layout = row.getRecipeLayout();
                if (layout.getRecipe() instanceof RecipeHolder<?> recipe && recipe.id().identifier().equals(id)) {
                    var pos = layout.getRect();
                    var button = layout.getRecipeTransferButtonArea();
                    int x = pos.getX() + button.getX();
                    int y = pos.getY() + button.getY();
                    if (button.getWidth() > 0 && button.getHeight() > 0
                            && bounds.contains(x, y)) {
                        return new Rect2i(x, y, button.getWidth(), button.getHeight());
                    }
                }
            }
        }
        return null;
    }

    @Nullable
    private static Rect2i smeltingTab(RecipesGui gui, IRecipeGuiLogic logic) {
        var target = logic.getRecipeCategories().stream().filter(c -> c.getRecipeType().equals(RecipeTypes.SMELTING))
                .findFirst().orElse(null);
        if (target == null) {
            return null;
        }
        var tabs = WcwtReflect.findDeclaredField(RecipesGui.class, "recipeGuiTabs")
                .flatMap(field -> WcwtReflect.readField(gui, field))
                .flatMap(owner -> WcwtReflect.findDeclaredField(owner.getClass(), "tabs")
                        .flatMap(field -> WcwtReflect.readField(owner, field))).orElse(null);
        if (tabs instanceof List<?> list) {
            for (Object entry : list) {
                if (entry instanceof RecipeGuiTab tab && tab.isSelected(target)) {
                    return WcwtReflect.findDeclaredField(RecipeGuiTab.class, "area")
                            .flatMap(field -> WcwtReflect.readField(tab, field))
                            .filter(ImmutableRect2i.class::isInstance).map(ImmutableRect2i.class::cast)
                            .map(WcwtJeiPractice::rect).orElse(null);
                }
            }
        }
        return null;
    }

    private static Rect2i rect(ImmutableRect2i area) {
        return new Rect2i(area.getX(), area.getY(), area.getWidth(), area.getHeight());
    }
}
