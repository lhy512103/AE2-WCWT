package com.lhy.wcwt.client.gui;

import com.lhy.wcwt.compat.emi.WcwtEmiPractice;
import com.lhy.wcwt.compat.jei.WcwtJeiPractice;
import com.lhy.wcwt.practice.WcwtPracticeStep;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

/** Describes the visible controls in an optional recipe viewer without changing its state. */
public final class WcwtPracticeRecipeView {
    public record Search(String text, Rect2i field, @Nullable Rect2i results) {}
    public record Page(Rect2i bounds, boolean smelting, @Nullable Rect2i smeltingTab, @Nullable Rect2i transfer,
                       @Nullable Rect2i nextPage) {}

    private WcwtPracticeRecipeView() {}

    public static boolean isTransfer(WcwtPracticeStep step) {
        return step == WcwtPracticeStep.TRANSFER_IRON || step == WcwtPracticeStep.TRANSFER_GOLD
                || step == WcwtPracticeStep.TRANSFER_AGAIN;
    }

    public static Item ingredient(WcwtPracticeStep step) {
        return step == WcwtPracticeStep.TRANSFER_IRON ? Items.IRON_INGOT : Items.GOLD_INGOT;
    }

    public static ResourceLocation recipeId(Item ingredient) {
        return ResourceLocation.withDefaultNamespace(ingredient == Items.IRON_INGOT
                ? "iron_ingot_from_smelting_raw_iron" : "gold_ingot_from_smelting_raw_gold");
    }

    @Nullable
    public static Search search(Item ingredient) {
        try {
            if (ModList.get().isLoaded("emi")) {
                var search = WcwtEmiPractice.search(ingredient);
                if (search != null) {
                    return search;
                }
            }
            return ModList.get().isLoaded("jei") ? WcwtJeiPractice.search(ingredient) : null;
        } catch (LinkageError ignored) {
            return null;
        }
    }

    @Nullable
    public static Page page(Screen screen, WcwtPracticeStep step) {
        var id = recipeId(ingredient(step));
        try {
            if (ModList.get().isLoaded("emi")) {
                var page = WcwtEmiPractice.page(screen, id);
                if (page != null) {
                    return page;
                }
            }
            return ModList.get().isLoaded("jei") ? WcwtJeiPractice.page(screen, id) : null;
        } catch (LinkageError ignored) {
            return null;
        }
    }

    public static Rect2i widgetBounds(AbstractWidget widget) {
        return new Rect2i(widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight());
    }

    public static void openRecipes(Item result) {
        try {
            if (ModList.get().isLoaded("emi")) {
                WcwtEmiPractice.openRecipes(result);
            } else if (ModList.get().isLoaded("jei")) {
                WcwtJeiPractice.openRecipes(result);
            }
        } catch (LinkageError ignored) {
            // A recipe viewer can still be used through its own controls.
        }
    }
}
