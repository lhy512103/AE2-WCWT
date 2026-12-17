package com.lhy.wcwt.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.GTRecipe.Content;
import com.lhy.wcwt.TestBootstrap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

class GtceuRecipeInputsTest {
    private static Item circuit;
    private static Item mold;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        circuit = Items.COMPASS;
        mold = Items.BOWL;
    }

    /** GTCEu 7: what the machine keeps is missing from the inputs. */
    @Test
    void circuitsShownAsCatalystsAreEncoded() {
        var recipe = new GTRecipe(Map.of());
        var inputs = List.of(stack(Items.IRON_INGOT, 4));
        var catalysts = List.of(stack(mold, 1), stack(circuit, 1));

        assertEquals(List.of(stack(Items.IRON_INGOT, 4), stack(circuit, 1)),
                select(recipe, inputs, catalysts, true, true));
        assertEquals(inputs, select(recipe, inputs, catalysts, true, false));
        assertEquals(List.of(stack(Items.IRON_INGOT, 4), stack(mold, 1), stack(circuit, 1)),
                select(recipe, inputs, catalysts, false, true));
    }

    /** GTCEu 8: what the machine keeps is an input like any other. */
    @Test
    void inputsTheMachineKeepsAreRecognized() {
        var recipe = new GTRecipe(Map.of("item", List.of(
                content(Items.IRON_INGOT, 4, 10_000), content(mold, 1, 0), content(circuit, 1, 0))));
        var inputs = List.of(stack(Items.IRON_INGOT, 4), stack(mold, 1), stack(circuit, 1));

        for (Object viewerRecipe : List.of(recipe, new GTRecipe.EmiWrapper(recipe))) {
            assertEquals(List.of(stack(Items.IRON_INGOT, 4), stack(circuit, 1)),
                    select(viewerRecipe, inputs, List.of(), true, true));
            assertEquals(List.of(stack(Items.IRON_INGOT, 4)), select(viewerRecipe, inputs, List.of(), true, false));
            assertEquals(inputs, select(viewerRecipe, inputs, List.of(), false, true));
        }
    }

    @Test
    void anItemThatIsBothUsedUpAndKeptStaysOnce() {
        var recipe = new GTRecipe(Map.of("item", List.of(content(mold, 1, 0), content(mold, 2, 10_000))));

        assertEquals(List.of(stack(mold, 2)),
                select(recipe, List.of(stack(mold, 1), stack(mold, 2)), List.of(), true, true));
    }

    @Test
    void otherRecipesAreUntouched() {
        var inputs = List.of(stack(Items.IRON_INGOT, 4));

        assertSame(inputs, select(new Object(), inputs, List.of(stack(circuit, 1)), true, true));
        assertSame(inputs, select(null, inputs, List.of(stack(circuit, 1)), true, true));
    }

    private static List<GenericStack> select(Object recipe, List<GenericStack> inputs, List<GenericStack> catalysts,
                                             boolean removeKept, boolean keepCircuits) {
        return GtceuRecipeInputs.forPattern(recipe, inputs, () -> catalysts, removeKept, keepCircuits,
                BuiltInRegistries.ITEM.getKey(circuit));
    }

    private static Content content(Item item, int count, int chance) {
        return new Content(new SizedIngredient(Ingredient.of(item), count), chance, 10_000);
    }

    private static GenericStack stack(Item item, long amount) {
        return new GenericStack(AEItemKey.of(item), amount);
    }
}
