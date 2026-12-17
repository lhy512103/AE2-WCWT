package com.lhy.wcwt.client;

import appeng.client.gui.me.common.RepoSlot;
import com.lhy.wcwt.compat.CompatErrors;
import com.lhy.wcwt.compat.ExtendedAePlusUploadCompat;
import com.lhy.wcwt.compat.jei.WcwtJeiBookmarkKeys;
import com.lhy.wcwt.compat.reflect.WcwtReflect;
import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/** Finds the name of whatever the player points at, for the search fields of the terminal. */
final class HoveredName {
    private static final String PLUS = "extendedae_plus";

    /** A class of ExtendedAE Plus that talks to JEI. It depends on the version which one exists. */
    private record Runtime(String className, String getter) {
        private boolean isPresent() {
            return WcwtReflect.findClass(PLUS, className).isPresent()
                    && WcwtReflect.invokeStatic(PLUS, className, getter).isPresent();
        }
    }

    private static final List<Runtime> RUNTIMES = List.of(
            new Runtime("com.extendedae_plus.compat.jei.JeiRuntimeCompat", "getRuntime"),
            new Runtime("com.extendedae_plus.integration.jei.JeiRuntimeProxy", "get"));

    private HoveredName() {
    }

    static @Nullable String find(@Nullable Slot hoveredSlot) {
        String name = fromExtendedAePlus();
        if (isBlank(name) && ModList.get().isLoaded("jei")) {
            name = Jei.hoveredName();
        }
        if (isBlank(name)) {
            name = fromSlot(hoveredSlot);
        }
        return isBlank(name) ? null : name;
    }

    /** Only loaded while JEI is installed. */
    private static final class Jei {
        private static @Nullable String hoveredName() {
            return WcwtJeiBookmarkKeys.getHoveredIngredientDisplayName();
        }
    }

    private static @Nullable String fromSlot(@Nullable Slot slot) {
        if (slot instanceof RepoSlot repoSlot) {
            var entry = repoSlot.getEntry();
            if (entry != null && entry.getWhat() != null) {
                return entry.getWhat().getDisplayName().getString();
            }
        }
        return slot != null && slot.hasItem() ? slot.getItem().getHoverName().getString() : null;
    }

    private static @Nullable String fromExtendedAePlus() {
        for (var runtime : RUNTIMES) {
            if (!runtime.isPresent()) {
                continue;
            }
            String ingredient = WcwtReflect.invokeStatic(PLUS, runtime.className(), "getIngredientUnderMouse")
                    .flatMap(HoveredName::unwrap)
                    .flatMap(found -> WcwtReflect.invokeStatic(PLUS, runtime.className(),
                            "getTypedIngredientDisplayName", new Class<?>[]{Object.class}, found))
                    .filter(String.class::isInstance)
                    .map(String.class::cast)
                    .orElse(null);
            if (!isBlank(ingredient)) {
                return ingredient;
            }
            return WcwtReflect.invokeStatic(PLUS, runtime.className(), "getRecipeBookmarkUnderMouse")
                    .flatMap(HoveredName::unwrap)
                    .map(HoveredName::fromRecipeBookmark)
                    .orElse(null);
        }
        return null;
    }

    private static Optional<Object> unwrap(Object value) {
        return value instanceof Optional<?> optional ? optional.map(Object.class::cast) : Optional.empty();
    }

    /** The name of the machines that run the recipe if it is known, otherwise the name of its product. */
    private static @Nullable String fromRecipeBookmark(Object bookmark) {
        try {
            var recipe = recipeOf(bookmark);
            String machine = recipe == null ? null : ExtendedAePlusUploadCompat.mapRecipeTypeToSearchKey(recipe);
            if (isBlank(machine)) {
                machine = ExtendedAePlusUploadCompat.deriveSearchKeyFromUnknownRecipe(bookmark);
            }
            if (!isBlank(machine)) {
                return machine;
            }
            var level = Minecraft.getInstance().level;
            if (recipe != null && level != null) {
                var result = recipe.getResultItem(level.registryAccess());
                return result.isEmpty() ? null : result.getHoverName().getString();
            }
        } catch (Throwable e) {
            CompatErrors.report("read the recipe of a JEI bookmark", e);
        }
        return null;
    }

    private static @Nullable Recipe<?> recipeOf(Object bookmark) {
        var holder = WcwtReflect.findMethod(bookmark.getClass(), "getRecipe")
                .flatMap(method -> WcwtReflect.invoke(bookmark, method))
                .flatMap(HoveredName::unwrap)
                .orElse(null);
        if (holder == null || holder instanceof Recipe<?>) {
            return (Recipe<?>) holder;
        }
        if (holder instanceof RecipeHolder<?> recipeHolder) {
            return recipeHolder.value();
        }
        return WcwtReflect.findMethod(holder.getClass(), "value")
                .flatMap(method -> WcwtReflect.invoke(holder, method))
                .map(value -> value instanceof Recipe<?> recipe ? recipe : null)
                .orElse(null);
    }

    private static boolean isBlank(@Nullable String name) {
        return name == null || name.isBlank();
    }
}
