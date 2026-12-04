package com.lhy.wcwt.compat.emi;

import com.lhy.wcwt.client.gui.WcwtPracticeRecipeView;
import com.lhy.wcwt.compat.reflect.WcwtReflect;
import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.RecipeFillButtonWidget;
import dev.emi.emi.screen.EmiScreenManager;
import dev.emi.emi.screen.RecipeScreen;
import dev.emi.emi.screen.RecipeTab;
import dev.emi.emi.screen.WidgetGroup;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class WcwtEmiPractice {
    private WcwtEmiPractice() {}

    public static void openRecipes(Item result) {
        EmiApi.displayRecipes(EmiStack.of(result));
    }

    @Nullable
    public static WcwtPracticeRecipeView.Search search(Item ingredient) {
        var search = EmiScreenManager.search;
        if (search == null || !search.visible) {
            return null;
        }
        Rect2i results = null;
        var sidebar = EmiScreenManager.getSearchPanel();
        if (sidebar != null) {
            var spaces = sidebar.getSpaces();
            for (int index = 0; index < spaces.size(); index++) {
                var space = spaces.get(index);
                var page = space.getPage(index == 0 ? sidebar.page : 0);
                for (int i = 0; i < page.size(); i++) {
                    if (page.get(i).getEmiStacks().stream().anyMatch(stack -> stack.getItemStack().is(ingredient))) {
                        results = new Rect2i(space.getRawX(i), space.getRawY(i), 18, 18);
                        break;
                    }
                }
                if (results != null) {
                    break;
                }
            }
        }
        return new WcwtPracticeRecipeView.Search(EmiApi.getSearchText(), WcwtPracticeRecipeView.widgetBounds(search), results);
    }

    @Nullable
    public static WcwtPracticeRecipeView.Page page(Screen screen, ResourceLocation id) {
        if (!(screen instanceof RecipeScreen gui)) {
            return null;
        }
        var area = gui.getBounds();
        if (area.width() <= 0 || area.height() <= 0) {
            return null;
        }
        var bounds = new Rect2i(area.x(), area.y(), area.width(), area.height());
        boolean smelting = gui.getFocusedCategory() == VanillaEmiRecipeCategories.SMELTING;
        var transfer = smelting ? transfer(gui, id) : null;
        return new WcwtPracticeRecipeView.Page(bounds, smelting, smelting ? null : smeltingTab(gui, bounds),
                transfer, smelting && transfer == null ? nextPage(gui) : null);
    }

    @Nullable
    private static Rect2i transfer(RecipeScreen gui, ResourceLocation id) {
        var entries = WcwtReflect.findDeclaredField(RecipeScreen.class, "currentPage")
                .flatMap(field -> WcwtReflect.readField(gui, field)).orElse(null);
        if (entries instanceof List<?> list) {
            for (var entry : list) {
                if (entry instanceof WidgetGroup group && id.equals(group.recipe.getId())) {
                    for (var widget : group.widgets) {
                        if (widget instanceof RecipeFillButtonWidget) {
                            var area = widget.getBounds();
                            return new Rect2i(group.x() + area.x(), group.y() + area.y(), area.width(), area.height());
                        }
                    }
                }
            }
        }
        return null;
    }

    @Nullable
    private static Rect2i smeltingTab(RecipeScreen gui, Rect2i bounds) {
        int y = bounds.getY() + 13;
        int end = bounds.getX() + bounds.getWidth();
        for (int x = bounds.getX(); x < end; x++) {
            RecipeTab tab = gui.getTabAt(x, y);
            if (tab != null && tab.category == VanillaEmiRecipeCategories.SMELTING) {
                return new Rect2i(x, y - 12, Math.min(24, end - x), 24);
            }
        }
        return null;
    }

    @Nullable
    private static Rect2i nextPage(RecipeScreen gui) {
        var arrows = WcwtReflect.findDeclaredField(RecipeScreen.class, "arrows")
                .flatMap(field -> WcwtReflect.readField(gui, field)).orElse(null);
        if (arrows instanceof List<?> entries && entries.size() == 6
                && entries.getLast() instanceof AbstractWidget next && next.active) {
            return WcwtPracticeRecipeView.widgetBounds(next);
        }
        return null;
    }
}
