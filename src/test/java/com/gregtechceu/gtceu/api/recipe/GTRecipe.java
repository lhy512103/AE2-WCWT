package com.gregtechceu.gtceu.api.recipe;

import java.util.List;
import java.util.Map;

/** Looks like GTCEu's recipe to {@link com.lhy.wcwt.compat.GtceuRecipeInputs}. */
public class GTRecipe {
    public final Map<String, List<Content>> inputs;
    public final Map<String, List<Content>> tickInputs = Map.of();

    public GTRecipe(Map<String, List<Content>> inputs) {
        this.inputs = inputs;
    }

    public record Content(Object content, int chance, int maxChance) {
    }

    /** What EMI sees. */
    public static class EmiWrapper {
        final GTRecipe recipe;

        public EmiWrapper(GTRecipe recipe) {
            this.recipe = recipe;
        }
    }
}
