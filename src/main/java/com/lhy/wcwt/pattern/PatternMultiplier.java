package com.lhy.wcwt.pattern;

import java.util.function.UnaryOperator;

/** The changes to processing patterns that the terminal has a button for. Sent by ordinal. */
public enum PatternMultiplier {
    SWAP("⇄", "gui.wcwt.multiplier.swap", ProcessingStacks::withRotatedOutputs),
    TIMES_2("×2", "gui.wcwt.multiplier.times2", stacks -> stacks.multiplied(2)),
    TIMES_3("×3", "gui.wcwt.multiplier.times3", stacks -> stacks.multiplied(3)),
    TIMES_5("×5", "gui.wcwt.multiplier.times5", stacks -> stacks.multiplied(5)),
    EQUALS_1("=1", "gui.wcwt.multiplier.equals1", ProcessingStacks::withSmallestRatio),
    DIVIDE_2("÷2", "gui.wcwt.multiplier.divide2", stacks -> stacks.divided(2)),
    DIVIDE_3("÷3", "gui.wcwt.multiplier.divide3", stacks -> stacks.divided(3)),
    DIVIDE_5("÷5", "gui.wcwt.multiplier.divide5", stacks -> stacks.divided(5));

    private final String display;
    private final String translationKey;
    private final UnaryOperator<ProcessingStacks> edit;

    PatternMultiplier(String display, String translationKey, UnaryOperator<ProcessingStacks> edit) {
        this.display = display;
        this.translationKey = translationKey;
        this.edit = edit;
    }

    public String getDisplay() {
        return display;
    }

    public String getTranslationKey() {
        return translationKey;
    }

    public UnaryOperator<ProcessingStacks> edit() {
        return edit;
    }
}
