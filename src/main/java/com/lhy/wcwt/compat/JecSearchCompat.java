package com.lhy.wcwt.compat;

import com.lhy.wcwt.WcwtMod;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public final class JecSearchCompat {
    private static final String MOD_ID = "jecharacters";
    /** Set once the Just Enough Characters API fails to link, so every searched entry does not retry it. */
    private static volatile boolean broken;

    private JecSearchCompat() {
    }

    public static boolean contains(@Nullable String text, @Nullable String query) {
        if (text == null) {
            return false;
        }
        if (query == null || query.isEmpty()) {
            return true;
        }
        if (hasPinyinSearch() && Impl.contains(text, query, null, null)) {
            return true;
        }
        return text.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT));
    }

    public static boolean containsNormalized(String text, String lowerText, String lowerQuery) {
        return (hasPinyinSearch() && Impl.contains(text, lowerQuery, lowerText, lowerQuery))
                || lowerText.contains(lowerQuery);
    }

    private static boolean hasPinyinSearch() {
        var mods = ModList.get();
        return !broken && mods != null && mods.isLoaded(MOD_ID);
    }

    private static final class Impl {
        private Impl() {
        }

        static boolean contains(String text, String query, @Nullable String lowerText, @Nullable String lowerQuery) {
            try {
                if (me.towdium.jecharacters.utils.Match.contains(text, (CharSequence) query)) {
                    return true;
                }
                String candidate = lowerText == null ? text.toLowerCase(Locale.ROOT) : lowerText;
                String normalizedQuery = lowerQuery == null ? query.toLowerCase(Locale.ROOT) : lowerQuery;
                return (!text.equals(candidate) || !query.equals(normalizedQuery))
                        && me.towdium.jecharacters.utils.Match.contains(candidate, (CharSequence) normalizedQuery);
            } catch (LinkageError e) {
                broken = true;
                WcwtMod.LOGGER.warn("WCWT: Just Enough Characters search integration disabled, its API changed", e);
                return false;
            } catch (RuntimeException ignored) {
                return false;
            }
        }
    }
}
