package com.lhy.wcwt.menu;

import appeng.api.stacks.AEItemKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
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
    private @Nullable RecipeManager recipeManager;

    /** Returns whether the recipes were looked up again. */
    boolean setInput(@Nullable AEItemKey newInput, Level level) {
        var newManager = newInput == null ? null : level.getRecipeManager();
        if (Objects.equals(newInput, input) && newManager == recipeManager) {
            return false;
        }
        input = newInput;
        recipeManager = newManager;
        recipes = newInput == null ? List.of() : List.copyOf(newManager.getRecipesFor(RecipeType.STONECUTTING,
                new SingleRecipeInput(newInput.toStack()), level));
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
