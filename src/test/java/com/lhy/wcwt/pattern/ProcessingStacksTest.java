package com.lhy.wcwt.pattern;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import com.lhy.wcwt.TestBootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProcessingStacksTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    private static GenericStack of(Item item, long amount) {
        return new GenericStack(AEItemKey.of(item), amount);
    }

    private static final class Samples {
        static final ProcessingStacks RECIPE = new ProcessingStacks(
                Arrays.asList(of(Items.IRON_ORE, 4), null, of(Items.COAL, 6)),
                Arrays.asList(of(Items.IRON_INGOT, 2), null, of(Items.IRON_NUGGET, 8), of(Items.GRAVEL, 10)));
    }

    @Test
    void scalesEveryAmountAndKeepsEmptySlots() {
        var scaled = Samples.RECIPE.multiplied(3);
        assertEquals(Arrays.asList(of(Items.IRON_ORE, 12), null, of(Items.COAL, 18)), scaled.inputs());
        assertEquals(Samples.RECIPE, scaled.divided(3));
        assertEquals(Samples.RECIPE.divided(2), scaled.withSmallestRatio());
    }

    @Test
    void refusesChangesThatWouldLoseAmounts() {
        assertSame(Samples.RECIPE, Samples.RECIPE.divided(4));
        var large = new ProcessingStacks(List.of(of(Items.IRON_ORE, 500_000)), List.of(of(Items.IRON_INGOT, 1)));
        assertSame(large, large.multiplied(2));
        var overflowing = new ProcessingStacks(List.of(of(Items.IRON_ORE, Long.MAX_VALUE)),
                List.of(of(Items.IRON_INGOT, 1)));
        assertSame(overflowing, overflowing.multiplied(5));
    }

    @Test
    void smallestRatioIsKept() {
        var smallest = Samples.RECIPE.withSmallestRatio();
        assertSame(smallest, smallest.withSmallestRatio());
        var empty = new ProcessingStacks(Arrays.asList(null, null), Arrays.asList((GenericStack) null));
        assertSame(empty, empty.withSmallestRatio());
    }

    @Test
    void rotatesOnlyFilledOutputs() {
        var rotated = Samples.RECIPE.withRotatedOutputs();
        assertEquals(Arrays.asList(of(Items.IRON_NUGGET, 8), null, of(Items.GRAVEL, 10), of(Items.IRON_INGOT, 2)),
                rotated.outputs());
        assertEquals(Samples.RECIPE, rotated.withRotatedOutputs().withRotatedOutputs());
        var single = new ProcessingStacks(Samples.RECIPE.inputs(), Arrays.asList(of(Items.IRON_INGOT, 2), null));
        assertSame(single, single.withRotatedOutputs());
    }

    @Test
    void replacesAndRemoves() {
        var iron = AEItemKey.of(Items.IRON_ORE);
        assertEquals(of(Items.GOLD_ORE, 4),
                Samples.RECIPE.withReplaced(iron, AEItemKey.of(Items.GOLD_ORE)).inputs().getFirst());
        assertEquals(Arrays.asList(null, null, of(Items.COAL, 6)),
                Samples.RECIPE.withReplaced(iron, null).inputs());
        assertSame(Samples.RECIPE, Samples.RECIPE.withReplaced(AEItemKey.of(Items.DIAMOND), null));
    }

    @Test
    void knowsWhatCanBeEncoded() {
        assertTrue(Samples.RECIPE.isEncodable());
        assertFalse(Samples.RECIPE.withReplaced(AEItemKey.of(Items.IRON_INGOT), null).isEncodable());
        assertFalse(new ProcessingStacks(Arrays.asList((GenericStack) null), List.of(of(Items.COAL, 1))).isEncodable());
    }

    @Test
    void mergesEqualIngredients() {
        assertEquals(List.of(of(Items.IRON_ORE, 5), of(Items.COAL, 6)), ProcessingStacks.merge(Arrays.asList(
                null, of(Items.IRON_ORE, 4), of(Items.COAL, 6), null, of(Items.IRON_ORE, 1))));
        // An amount that does not fit into one stack must not get lost.
        assertEquals(List.of(of(Items.IRON_ORE, Long.MAX_VALUE), of(Items.IRON_ORE, 3)), ProcessingStacks.merge(
                List.of(of(Items.IRON_ORE, Long.MAX_VALUE - 1), of(Items.IRON_ORE, 4))));
    }
}
