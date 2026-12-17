package com.lhy.wcwt.compat;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import com.lhy.wcwt.config.WcwtClientConfig;
import com.lhy.wcwt.util.ResourceLocationCompat;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Decides which inputs of a GTCEu recipe belong in a processing pattern. Machines do not use up programmed circuits,
 * molds and lenses. GTCEu up to version 7 shows those as catalysts and not as inputs, later versions show them as
 * ordinary inputs.
 */
public final class GtceuRecipeInputs {
    private static final String GTCEU_PACKAGE = "com.gregtechceu.gtceu.";
    private static final ResourceLocation PROGRAMMED_CIRCUIT =
            ResourceLocationCompat.id("gtceu", "programmed_circuit");

    private GtceuRecipeInputs() {
    }

    /**
     * @param recipe    the recipe as JEI or EMI knows it; recipes of other mods keep their inputs unchanged
     * @param catalysts what the recipe viewer shows as catalysts
     */
    public static List<@Nullable GenericStack> forPattern(@Nullable Object recipe,
            List<@Nullable GenericStack> inputs, Supplier<List<@Nullable GenericStack>> catalysts) {
        if (!isGtceuRecipe(recipe)) {
            return inputs;
        }
        boolean removeKept = WcwtClientConfig.filterGtceuNonConsumablePatternInputs();
        // Circuits select the recipe, so they can be encoded even if the rest is left out.
        boolean keepCircuits = WcwtClientConfig.keepGtceuProgrammedCircuitWhenFilteringNonConsumables();
        Predicate<AEKey> encodedIfKept =
                key -> !removeKept || keepCircuits && PROGRAMMED_CIRCUIT.equals(key.getId());

        List<@Nullable GenericStack> shownAsCatalysts = catalysts.get();
        List<@Nullable GenericStack> result = new ArrayList<>(inputs.size() + shownAsCatalysts.size());
        // An input can be used up and kept at the same time, so each kept ingredient only stands for one input.
        List<Predicate<ItemStack>> keptIngredients =
                shownAsCatalysts.isEmpty() ? keptIngredients(recipe) : new ArrayList<>();
        for (GenericStack input : inputs) {
            if (input == null || !removeFirstMatch(keptIngredients, input.what()) || encodedIfKept.test(input.what())) {
                result.add(input);
            }
        }
        for (GenericStack catalyst : shownAsCatalysts) {
            if (catalyst != null && encodedIfKept.test(catalyst.what())) {
                result.add(catalyst);
            }
        }
        return result;
    }

    private static boolean isGtceuRecipe(@Nullable Object recipe) {
        for (Class<?> type = recipe == null ? null : recipe.getClass(); type != null; type = type.getSuperclass()) {
            if (type.getName().startsWith(GTCEU_PACKAGE)) {
                return true;
            }
        }
        return false;
    }

    private static List<Predicate<ItemStack>> keptIngredients(Object viewerRecipe) {
        List<Predicate<ItemStack>> result = new ArrayList<>();
        // JEI and EMI may wrap the recipe.
        Object recipe = readField(viewerRecipe, "inputs") instanceof Map<?, ?> ? viewerRecipe
                : readField(viewerRecipe, "recipe");
        for (String name : List.of("inputs", "tickInputs")) {
            if (!(readField(recipe, name) instanceof Map<?, ?> contentsByCapability)) {
                continue;
            }
            for (Object contents : contentsByCapability.values()) {
                if (!(contents instanceof Iterable<?> iterable)) {
                    continue;
                }
                for (Object content : iterable) {
                    if (!(readField(content, "chance") instanceof Number chance) || chance.doubleValue() != 0) {
                        continue;
                    }
                    Object ingredient = readField(content, "content");
                    if (ingredient instanceof Ingredient item) {
                        result.add(item);
                    } else if (ingredient instanceof ItemStack stack && !stack.isEmpty()) {
                        result.add(candidate -> ItemStack.isSameItemSameTags(stack, candidate));
                    }
                }
            }
        }
        return result;
    }

    private static boolean removeFirstMatch(List<Predicate<ItemStack>> matchers, AEKey key) {
        if (matchers.isEmpty() || !(key instanceof AEItemKey itemKey)) {
            return false;
        }
        ItemStack stack = itemKey.toStack();
        for (int i = 0; i < matchers.size(); i++) {
            if (matchers.get(i).test(stack)) {
                matchers.remove(i);
                return true;
            }
        }
        return false;
    }

    /** The class that declares the field may be a superclass, for example for recipes of GTCEu addons. */
    @Nullable
    private static Object readField(@Nullable Object target, String name) {
        for (Class<?> type = target == null ? null : target.getClass(); type != null; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field.get(target);
            } catch (NoSuchFieldException ignored) {
                // Declared further up.
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                return null;
            }
        }
        return null;
    }
}
