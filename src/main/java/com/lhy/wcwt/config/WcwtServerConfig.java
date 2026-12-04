package com.lhy.wcwt.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * {@code config/wcwt-server.toml} 服务端配置。
 * 保存文件后 NeoForge 会重载，这里的 getter 会读取最新值。
 */
public final class WcwtServerConfig {
    public static final int MIN_TOOLKIT_SLOTS = 18;
    public static final int MAX_TOOLKIT_SLOTS = 640;
    private static final int DEFAULT_TOOLKIT_SLOTS = 64;

    public static final int MIN_SYNCED_PROVIDER_SLOTS = 64;
    public static final int MAX_SYNCED_PROVIDER_SLOTS = 8192;
    private static final int DEFAULT_SYNCED_PROVIDER_SLOTS = 1024;
    public static final int MIN_SYNCED_SLOTS_TOTAL = 256;
    public static final int MAX_SYNCED_SLOTS_TOTAL = 65536;
    private static final int DEFAULT_SYNCED_SLOTS_TOTAL = 8192;

    public static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.IntValue TOOLKIT_SLOT_COUNT;
    public static final ModConfigSpec.BooleanValue PATTERN_PROVIDER_ACTIVE_REFRESH;
    public static final ModConfigSpec.BooleanValue PRACTICE_ENABLED;
    public static final ModConfigSpec.IntValue MAX_SYNCED_SLOTS_PER_PROVIDER;
    public static final ModConfigSpec.IntValue MAX_SYNCED_SLOTS_TOTAL_VALUE;

    static {
        TOOLKIT_SLOT_COUNT = BUILDER
                .comment("Toolkit slot count. At least 18 slots are required for the two toolkit hotbars.")
                .translation("wcwt.config.toolkitSlotCount")
                .defineInRange("toolkitSlotCount", DEFAULT_TOOLKIT_SLOTS, MIN_TOOLKIT_SLOTS, MAX_TOOLKIT_SLOTS);
        PATTERN_PROVIDER_ACTIVE_REFRESH = BUILDER
                .comment("Whether the pattern management area actively refreshes provider lists while it is open.")
                .translation("wcwt.config.patternProviderActiveRefresh")
                .define("patternProviderActiveRefresh", true);
        PRACTICE_ENABLED = BUILDER
                .comment("Allow players to start the WCWT practice room from the beginner guide.")
                .define("practiceEnabled", true);
        MAX_SYNCED_SLOTS_PER_PROVIDER = BUILDER
                .comment("Max non-empty pattern slots synced to the client per provider in the pattern management area.",
                        "Slots beyond this limit are hidden in the terminal (a warning is logged).",
                        "Large values increase packet size; the whole provider list must stay under Minecraft's 8 MiB packet limit.")
                .translation("wcwt.config.maxSyncedSlotsPerProvider")
                .defineInRange("maxSyncedSlotsPerProvider", DEFAULT_SYNCED_PROVIDER_SLOTS,
                        MIN_SYNCED_PROVIDER_SLOTS, MAX_SYNCED_PROVIDER_SLOTS);
        MAX_SYNCED_SLOTS_TOTAL_VALUE = BUILDER
                .comment("Max non-empty pattern slots synced to the client across all providers in one list.",
                        "Patterns beyond this limit are hidden in the terminal (a warning is logged once).",
                        "Keeps the provider list packet under Minecraft's packet size limit on very large networks.")
                .translation("wcwt.config.maxSyncedSlotsTotal")
                .defineInRange("maxSyncedSlotsTotal", DEFAULT_SYNCED_SLOTS_TOTAL,
                        MIN_SYNCED_SLOTS_TOTAL, MAX_SYNCED_SLOTS_TOTAL);
        SPEC = BUILDER.build();
    }

    private WcwtServerConfig() {
    }

    public static int toolkitSlotCount() {
        return TOOLKIT_SLOT_COUNT.get();
    }

    public static void setToolkitSlotCount(int value) {
        TOOLKIT_SLOT_COUNT.set(value);
        SPEC.save();
    }

    public static boolean patternProviderActiveRefresh() {
        return PATTERN_PROVIDER_ACTIVE_REFRESH.get();
    }

    public static int maxSyncedSlotsPerProvider() {
        return MAX_SYNCED_SLOTS_PER_PROVIDER.get();
    }

    public static int maxSyncedSlotsTotal() {
        return MAX_SYNCED_SLOTS_TOTAL_VALUE.get();
    }

    public static void setPatternProviderActiveRefresh(boolean value) {
        PATTERN_PROVIDER_ACTIVE_REFRESH.set(value);
        SPEC.save();
    }
}
