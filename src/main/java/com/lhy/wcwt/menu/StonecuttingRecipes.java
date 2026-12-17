package com.lhy.wcwt.menu;

import appeng.api.stacks.AEItemKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;

/** The stonecutter recipes of one input. They are only looked up again when the input or the recipes change. */
final class StonecuttingRecipes {
    private List<RecipeHolder<StonecutterRecipe>> recipes = List.of();
    private @Nullable AEItemKey input;
    private @Nullable Object loadedRecipes;

    /** Returns whether the recipes were looked up again. */
    boolean setInput(@Nullable AEItemKey newInput, Level level) {
        // A client keeps its recipe manager when the server reloads its recipes, but not the collection in it.
        var newRecipes = newInput == null ? null : level.getRecipeManager().getRecipes();
        if (Objects.equals(newInput, input) && newRecipes == loadedRecipes) {
            return false;
        }
        input = newInput;
        loadedRecipes = newRecipes;
        recipes = newInput == null ? List.of() : List.copyOf(level.getRecipeManager().getRecipesFor(
                RecipeType.STONECUTTING, new SingleRecipeInput(newInput.toStack()), level));
        return true;
    }

    List<RecipeHolder<StonecutterRecipe>> list() {
        return recipes;
    }

    boolean has(int index) {
        return index >= 0 && index < recipes.size();
    }

    int indexOf(@Nullable ResourceLocation id) {
        for (int i = 0; i < recipes.size(); i++) {
            if (recipes.get(i).id().equals(id)) {
                return i;
            }
        }
        return -1;
    }
}
