package com.lhy.wcwt.practice;

import java.util.Locale;

public enum WcwtPracticeChapter {
    STORAGE(WcwtPracticeStep.TAKE_LOG, false),
    MANUAL(WcwtPracticeStep.FILL_INPUT, false),
    AUTOMATIC(WcwtPracticeStep.LOAD_AUTO_BLANK, true),
    MAPPING(WcwtPracticeStep.LOAD_MAPPING_BLANK, true);

    private final WcwtPracticeStep firstStep;
    private final boolean requiresRecipeViewer;

    WcwtPracticeChapter(WcwtPracticeStep firstStep, boolean requiresRecipeViewer) {
        this.firstStep = firstStep;
        this.requiresRecipeViewer = requiresRecipeViewer;
    }

    public WcwtPracticeStep firstStep() {
        return firstStep;
    }

    public boolean isAvailable(boolean autoUpload) {
        return !requiresRecipeViewer || autoUpload;
    }

    public String textKey() {
        return "gui.wcwt.practice.chapter." + name().toLowerCase(Locale.ROOT);
    }
}
