package com.lhy.wcwt.compat;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import com.lhy.wcwt.compat.reflect.WcwtReflect;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.crafting.FluidIngredient;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Decides which inputs of a GTCEu recipe belong in a processing pattern. Machines do not use up programmed circuits,
 * molds and lenses. GTCEu 7 shows those as catalysts and not as inputs, GTCEu 8 shows them as ordinary inputs.
 */
public final class GtceuRecipeInputs {
    private static final String GTCEU_PACKAGE = "com.gregtechceu.gtceu.";
    private static final ResourceLocation PROGRAMMED_CIRCUIT =
            ResourceLocation.fromNamespaceAndPath("gtceu", "programmed_circuit");

    private GtceuRecipeInputs() {
    }

    /**
     * @param recipe        the recipe as JEI or EMI knows it; recipes of other mods keep their inputs unchanged
     * @param catalysts     what the recipe viewer shows as catalysts
     * @param removeKept    leave out what the machine does not use up
     * @param keepCircuits  encode programmed circuits even then, because they select the recipe
     */
    public static List<@Nullable GenericStack> forPattern(@Nullable Object recipe,
            List<@Nullable GenericStack> inputs, Supplier<List<@Nullable GenericStack>> catalysts,
            boolean removeKept, boolean keepCircuits) {
        return forPattern(recipe, inputs, catalysts, removeKept, keepCircuits, PROGRAMMED_CIRCUIT);
    }

    static List<@Nullable GenericStack> forPattern(@Nullable Object recipe, List<@Nullable GenericStack> inputs,
            Supplier<List<@Nullable GenericStack>> catalysts, boolean removeKept, boolean keepCircuits,
            ResourceLocation circuitId) {
        if (!isGtceuRecipe(recipe)) {
            return inputs;
        }
        Predicate<AEKey> encodedIfKept = key -> !removeKept || keepCircuits && circuitId.equals(key.getId());
        var shownAsCatalysts = catalysts.get();
        var result = new ArrayList<@Nullable GenericStack>(inputs.size() + shownAsCatalysts.size());
        // An input can be used up and kept at the same time, so each kept ingredient only stands for one input.
        var keptIngredients = shownAsCatalysts.isEmpty() ? keptIngredients(recipe) : new ArrayList<Predicate<AEKey>>();
        for (var input : inputs) {
            if (input == null || !removeFirstMatch(keptIngredients, input.what()) || encodedIfKept.test(input.what())) {
                result.add(input);
            }
        }
        for (var catalyst : shownAsCatalysts) {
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

    private static List<Predicate<AEKey>> keptIngredients(Object viewerRecipe) {
        var result = new ArrayList<Predicate<AEKey>>();
        // JEI and EMI may wrap the recipe.
        var recipe = readField(viewerRecipe, "inputs") instanceof Map<?, ?> ? viewerRecipe
                : readField(viewerRecipe, "recipe");
        for (var name : List.of("inputs", "tickInputs")) {
            if (recipe == null || !(readField(recipe, name) instanceof Map<?, ?> contentsByCapability)) {
                continue;
            }
            for (var contents : contentsByCapability.values()) {
                if (!(contents instanceof Iterable<?> iterable)) {
                    continue;
                }
                for (var content : iterable) {
                    if (content != null && readField(content, "chance") instanceof Number chance
                            && chance.doubleValue() == 0) {
                        var matcher = matcherOf(readField(content, "content"));
                        if (matcher != null) {
                            result.add(matcher);
                        }
                    }
                }
            }
        }
        return result;
    }

    @Nullable
    private static Predicate<AEKey> matcherOf(@Nullable Object ingredient) {
        return switch (ingredient) {
            case SizedIngredient sized -> matcherOf(sized.ingredient());
            case SizedFluidIngredient sized -> matcherOf(sized.ingredient());
            case Ingredient item -> key -> key instanceof AEItemKey itemKey && item.test(itemKey.getReadOnlyStack());
            case FluidIngredient fluid -> key -> key instanceof AEFluidKey fluidKey && fluid.test(fluidKey.toStack(1));
            case null, default -> null;
        };
    }

    private static boolean removeFirstMatch(List<Predicate<AEKey>> matchers, AEKey key) {
        for (int i = 0; i < matchers.size(); i++) {
            if (matchers.get(i).test(key)) {
                matchers.remove(i);
                return true;
            }
        }
        return false;
    }

    /** The class that declares the field may be a superclass, for example for recipes of GTCEu addons. */
    @Nullable
    private static Object readField(Object target, String name) {
        for (Class<?> type = target.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            for (var field : type.getDeclaredFields()) {
                if (field.getName().equals(name)) {
                    return WcwtReflect.findDeclaredField(type, name)
                            .flatMap(found -> WcwtReflect.readField(target, found)).orElse(null);
                }
            }
        }
        return null;
    }
}
