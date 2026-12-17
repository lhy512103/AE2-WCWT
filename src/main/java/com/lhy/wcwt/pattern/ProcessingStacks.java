package com.lhy.wcwt.pattern;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import com.google.common.math.LongMath;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.UnaryOperator;

/**
 * The ingredients and products of a processing pattern, slot by slot; an empty slot is {@code null}.
 *
 * <p>An edit that does not apply returns the same instance, so callers can tell that nothing has to be written.
 */
public record ProcessingStacks(List<GenericStack> inputs, List<GenericStack> outputs) {
    /** The largest amount of one ingredient that AE2 lets players enter, in units of its type. */
    private static final long MAX_UNITS = 999_999L;

    /** Whether AE2 can encode this: it needs an ingredient and the primary product. */
    public boolean isEncodable() {
        return inputs.stream().anyMatch(Objects::nonNull) && !outputs.isEmpty() && outputs.getFirst() != null;
    }

    public ProcessingStacks multiplied(int factor) {
        return factor > 1 && all(stack -> stack.amount() <= MAX_UNITS * stack.what().getAmountPerUnit() / factor)
                ? mapAmounts(stack -> new GenericStack(stack.what(), stack.amount() * factor))
                : this;
    }

    public ProcessingStacks divided(long divisor) {
        return divisor > 1 && all(stack -> stack.amount() % divisor == 0)
                ? mapAmounts(stack -> new GenericStack(stack.what(), stack.amount() / divisor))
                : this;
    }

    /** Divides all amounts by their greatest common divisor. */
    public ProcessingStacks withSmallestRatio() {
        long divisor = 0L;
        for (var stacks : List.of(inputs, outputs)) {
            for (var stack : stacks) {
                if (stack != null && stack.amount() > 0L) {
                    divisor = gcd(divisor, stack.amount());
                }
            }
        }
        return divided(divisor);
    }

    /** Moves every product to the previous filled slot, which makes the second product the primary one. */
    public ProcessingStacks withRotatedOutputs() {
        var filled = new ArrayList<Integer>();
        for (int i = 0; i < outputs.size(); i++) {
            if (outputs.get(i) != null) {
                filled.add(i);
            }
        }
        if (filled.size() < 2) {
            return this;
        }
        var rotated = new ArrayList<>(outputs);
        for (int i = 0; i < filled.size(); i++) {
            rotated.set(filled.get(i), outputs.get(filled.get((i + 1) % filled.size())));
        }
        return new ProcessingStacks(inputs, rotated);
    }

    /** Replaces one ingredient or product everywhere, or removes it if there is no replacement. */
    public ProcessingStacks withReplaced(AEKey what, @Nullable AEKey replacement) {
        if (what.equals(replacement) || all(stack -> !stack.what().equals(what))) {
            return this;
        }
        return mapAmounts(stack -> replace(stack, what, replacement));
    }

    @Nullable
    static GenericStack replace(@Nullable GenericStack stack, AEKey what, @Nullable AEKey replacement) {
        if (stack == null || !stack.what().equals(what)) {
            return stack;
        }
        return replacement == null ? null : new GenericStack(replacement, stack.amount());
    }

    /** Adds up equal ingredients and moves them to the front, like AE2 does with recipes from a recipe viewer. */
    public static List<GenericStack> merge(List<GenericStack> stacks) {
        var merged = new ArrayList<GenericStack>();
        for (var stack : stacks) {
            if (stack == null) {
                continue;
            }
            int i = 0;
            while (i < merged.size() && !merged.get(i).what().equals(stack.what())) {
                i++;
            }
            if (i == merged.size()) {
                merged.add(stack);
                continue;
            }
            long present = merged.get(i).amount();
            long sum = LongMath.saturatedAdd(present, stack.amount());
            merged.set(i, new GenericStack(stack.what(), sum));
            long rest = stack.amount() - (sum - present);
            if (rest > 0) {
                merged.add(new GenericStack(stack.what(), rest));
            }
        }
        return merged;
    }

    private boolean all(java.util.function.Predicate<GenericStack> condition) {
        return inputs.stream().filter(Objects::nonNull).allMatch(condition)
                && outputs.stream().filter(Objects::nonNull).allMatch(condition);
    }

    private ProcessingStacks mapAmounts(UnaryOperator<GenericStack> change) {
        UnaryOperator<GenericStack> keepEmpty = stack -> stack == null ? null : change.apply(stack);
        return new ProcessingStacks(inputs.stream().map(keepEmpty).toList(), outputs.stream().map(keepEmpty).toList());
    }

    private static long gcd(long a, long b) {
        while (b != 0L) {
            long rest = a % b;
            a = b;
            b = rest;
        }
        return a;
    }
}
