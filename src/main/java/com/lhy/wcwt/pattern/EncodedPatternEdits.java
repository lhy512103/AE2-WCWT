package com.lhy.wcwt.pattern;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.ids.AEComponents;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.core.AELog;
import appeng.crafting.pattern.AECraftingPattern;
import appeng.crafting.pattern.AEProcessingPattern;
import com.lhy.wcwt.compat.AdvancedAePatternCompat;
import com.lhy.wcwt.compat.CompatErrors;
import com.lhy.wcwt.util.PatternUploadMetadata;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.function.UnaryOperator;

/**
 * Edits of patterns that are already encoded.
 *
 * <p>Each edit returns the new patterns, as many as were given, or the given stack itself if the edit does not apply to
 * it or would make it invalid. Nothing is thrown: these run for a whole row of patterns at once.
 */
public final class EncodedPatternEdits {
    private EncodedPatternEdits() {
    }

    /** Edits the amounts or order of a processing pattern, whether it has directions (Advanced AE) or not. */
    public static ItemStack editProcessing(ItemStack pattern, Level level, UnaryOperator<ProcessingStacks> edit) {
        return edit(pattern, () -> {
            var advanced = AdvancedAePatternCompat.view(pattern, level, false);
            if (advanced != null) {
                return encode(new ProcessingStacks(advanced.inputs(), advanced.outputs()), edit, advanced.dirMap());
            }
            return PatternDetailsHelper.decodePattern(pattern, level) instanceof AEProcessingPattern processing
                    ? encode(stacksOf(processing), edit, null)
                    : null;
        });
    }

    /** Replaces an ingredient or product, or removes it if there is no replacement. */
    public static ItemStack replace(ItemStack pattern, Level level, AEKey what, @Nullable AEKey replacement) {
        UnaryOperator<ProcessingStacks> edit = stacks -> stacks.withReplaced(what, replacement);
        return edit(pattern, () -> {
            var advanced = AdvancedAePatternCompat.view(pattern, level, false);
            if (advanced != null) {
                var directions = advanced.dirMap();
                if (directions.containsKey(what)) {
                    var direction = directions.remove(what);
                    if (replacement != null) {
                        directions.put(replacement, direction);
                    }
                }
                return encode(new ProcessingStacks(advanced.inputs(), advanced.outputs()), edit, directions);
            }
            return switch (PatternDetailsHelper.decodePattern(pattern, level)) {
                case AEProcessingPattern processing -> encode(stacksOf(processing), edit, null);
                case AECraftingPattern crafting -> replaceCraftingIngredient(crafting, level, what, replacement);
                case null, default -> null;
            };
        });
    }

    /** Sets the side from which an Advanced AE provider pushes an ingredient; {@code null} lets it choose. */
    public static ItemStack setDirection(ItemStack pattern, Level level, AEKey ingredient,
                                         @Nullable Direction direction) {
        return edit(pattern, () -> {
            var advanced = AdvancedAePatternCompat.view(pattern, level, true);
            if (advanced == null || !contains(advanced.inputs(), ingredient)) {
                return null;
            }
            advanced.dirMap().put(ingredient, direction);
            return AdvancedAePatternCompat.encode(advanced.inputs(), advanced.outputs(), advanced.dirMap());
        });
    }

    /** Changes what a crafting pattern may substitute; {@code null} keeps a setting. */
    public static ItemStack setSubstitutions(ItemStack pattern, Level level, @Nullable Boolean items,
                                             @Nullable Boolean fluids) {
        return edit(pattern, () -> {
            if (!(PatternDetailsHelper.decodePattern(pattern, level) instanceof AECraftingPattern crafting)) {
                return null;
            }
            boolean newItems = items != null ? items : crafting.canSubstitute();
            boolean newFluids = fluids != null ? fluids : crafting.canSubstituteFluids();
            if (newItems == crafting.canSubstitute() && newFluids == crafting.canSubstituteFluids()) {
                return null;
            }
            return encode(crafting, level, crafting.getSparseInputs(), newItems, newFluids);
        });
    }

    private interface Encoder {
        /** The edited pattern, or null to keep the original. */
        @Nullable
        ItemStack encode();
    }

    private static ItemStack edit(ItemStack pattern, Encoder encoder) {
        if (pattern.isEmpty()) {
            return pattern;
        }
        ItemStack edited;
        try {
            edited = encoder.encode();
        } catch (Exception | LinkageError e) {
            CompatErrors.report("edit an encoded pattern", e);
            return pattern;
        }
        if (edited == null || edited.isEmpty()) {
            return pattern;
        }
        // Encoded patterns stack, and the edit applies to all of them.
        edited.setCount(pattern.getCount());
        PatternUploadMetadata.write(edited, PatternUploadMetadata.getProviderSearchText(pattern));
        return edited;
    }

    private static boolean contains(List<GenericStack> stacks, AEKey key) {
        return stacks.stream().anyMatch(stack -> stack != null && stack.what().equals(key));
    }

    private static ProcessingStacks stacksOf(AEProcessingPattern pattern) {
        return new ProcessingStacks(pattern.getSparseInputs(), pattern.getSparseOutputs());
    }

    @Nullable
    private static ItemStack encode(ProcessingStacks stacks, UnaryOperator<ProcessingStacks> edit,
                                    @Nullable HashMap<AEKey, Direction> directions) {
        var edited = edit.apply(stacks);
        if (edited == stacks || !edited.isEncodable()) {
            return null;
        }
        return directions != null
                ? AdvancedAePatternCompat.encode(edited.inputs(), edited.outputs(), directions)
                : PatternDetailsHelper.encodeProcessingPattern(edited.inputs(), edited.outputs());
    }

    @Nullable
    private static ItemStack replaceCraftingIngredient(AECraftingPattern pattern, Level level, AEKey what,
                                                       @Nullable AEKey replacement) {
        if (!(what instanceof AEItemKey) || replacement != null && !(replacement instanceof AEItemKey)
                || !contains(pattern.getSparseInputs(), what)) {
            return null;
        }
        var inputs = pattern.getSparseInputs().stream()
                .map(stack -> ProcessingStacks.replace(stack, what, replacement)).toList();
        if (inputs.stream().allMatch(Objects::isNull)) {
            return null;
        }
        var edited = encode(pattern, level, inputs, pattern.canSubstitute(), pattern.canSubstituteFluids());
        if (edited == null) {
            return null;
        }
        try {
            new AECraftingPattern(AEItemKey.of(edited), level);
            return edited;
        } catch (RuntimeException e) {
            AELog.debug("The recipe does not accept the replacement: %s", e.getMessage());
            return null;
        }
    }

    @Nullable
    @SuppressWarnings("unchecked")
    private static ItemStack encode(AECraftingPattern pattern, Level level, List<GenericStack> inputs,
                                    boolean substituteItems, boolean substituteFluids) {
        var recipe = recipeOf(pattern, level);
        var output = toItem(pattern.getPrimaryOutput());
        if (recipe == null || output.isEmpty()) {
            return null;
        }
        return PatternDetailsHelper.encodeCraftingPattern((RecipeHolder<CraftingRecipe>) recipe,
                inputs.stream().map(EncodedPatternEdits::toItem).toArray(ItemStack[]::new), output,
                substituteItems, substituteFluids);
    }

    @Nullable
    private static RecipeHolder<?> recipeOf(AECraftingPattern pattern, Level level) {
        var encoded = pattern.getDefinition().get(AEComponents.ENCODED_CRAFTING_PATTERN);
        return encoded == null ? null : level.getRecipeManager().byKey(encoded.recipeId())
                .filter(holder -> holder.value() instanceof CraftingRecipe).orElse(null);
    }

    private static ItemStack toItem(@Nullable GenericStack stack) {
        return stack != null && stack.what() instanceof AEItemKey item
                ? item.toStack((int) Math.min(stack.amount(), item.getMaxStackSize()))
                : ItemStack.EMPTY;
    }
}
