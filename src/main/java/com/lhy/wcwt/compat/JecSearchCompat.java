package com.lhy.wcwt.compat;

import com.lhy.wcwt.WcwtMod;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.Locale;

public final class JecSearchCompat {
    private static final String MOD_ID = "jecharacters";
    private static volatile boolean initialized;
    private static volatile boolean broken;
    private static volatile Method matchContains;

    private JecSearchCompat() {
    }

    public static boolean contains(@Nullable String text, @Nullable String query) {
        if (text == null) {
            return false;
        }
        if (query == null || query.isEmpty()) {
            return true;
        }
        if (!broken && ModList.get().isLoaded(MOD_ID) && invokeContains(text, query, text.toLowerCase(Locale.ROOT), query.toLowerCase(Locale.ROOT))) {
            return true;
        }
        return text.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT));
    }

    public static boolean containsNormalized(String text, String lowerText, String lowerQuery) {
        return (hasPinyinSearch() && invokeContains(text, lowerQuery, lowerText, lowerQuery))
                || lowerText.contains(lowerQuery);
    }

    private static boolean hasPinyinSearch() {
        return !broken && ModList.get().isLoaded(MOD_ID);
    }

    private static boolean invokeContains(String text, String query, String lowerText, String lowerQuery) {
        if (!initialized) {
            initialized = true;
            try {
                Class<?> matchClass = Class.forName("me.towdium.jecharacters.utils.Match");
                matchContains = matchClass.getMethod("contains", String.class, CharSequence.class);
            } catch (Throwable e) {
                broken = true;
                WcwtMod.LOGGER.warn("WCWT: Just Enough Characters search integration disabled, its API changed", e);
                return false;
            }
        }
        if (matchContains == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(matchContains.invoke(null, text, query))
                    || (!text.equals(lowerText) || !query.equals(lowerQuery))
                            && Boolean.TRUE.equals(matchContains.invoke(null, lowerText, lowerQuery));
        } catch (Throwable ignored) {
            return false;
        }
    }
}
