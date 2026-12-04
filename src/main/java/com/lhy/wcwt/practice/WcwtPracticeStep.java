package com.lhy.wcwt.practice;

import java.util.Locale;

public enum WcwtPracticeStep {
    INACTIVE,
    TAKE_LOG,
    RETURN_LOG,
    FILL_INPUT,
    FILL_OUTPUT,
    ENCODE_MANUAL,
    UPLOAD_MANUAL,
    ENABLE_UPLOAD,
    TRANSFER_IRON,
    ENCODE_IRON,
    TRANSFER_GOLD,
    SAVE_MAPPING,
    TRANSFER_AGAIN,
    ENCODE_GOLD,
    FINISHED,
    FINISHED_BASIC;

    public String textKey() {
        return "gui.wcwt.practice.step." + name().toLowerCase(Locale.ROOT);
    }
}
