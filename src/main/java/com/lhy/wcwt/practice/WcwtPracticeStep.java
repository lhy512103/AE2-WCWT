package com.lhy.wcwt.practice;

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
    FINISHED_BASIC,
    LOAD_AUTO_BLANK,
    LOAD_MAPPING_BLANK;

    public WcwtPracticeChapter chapter() {
        return switch (this) {
            case INACTIVE, TAKE_LOG, RETURN_LOG -> WcwtPracticeChapter.STORAGE;
            case FILL_INPUT, FILL_OUTPUT, ENCODE_MANUAL, UPLOAD_MANUAL, FINISHED_BASIC -> WcwtPracticeChapter.MANUAL;
            case LOAD_AUTO_BLANK, ENABLE_UPLOAD, TRANSFER_IRON, ENCODE_IRON -> WcwtPracticeChapter.AUTOMATIC;
            case LOAD_MAPPING_BLANK, TRANSFER_GOLD, SAVE_MAPPING, TRANSFER_AGAIN, ENCODE_GOLD, FINISHED -> WcwtPracticeChapter.MAPPING;
        };
    }
}
