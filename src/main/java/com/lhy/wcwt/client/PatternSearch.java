package com.lhy.wcwt.client;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.AEItemKey;
import com.lhy.wcwt.client.ProviderListSettings.SearchMode;
import com.lhy.wcwt.compat.JecSearchCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

/** Finds patterns by the translated names of what they use and make. */
final class PatternSearch {
    private static final int MAX_REMEMBERED_PATTERNS = 4096;

    /** A name that does not have to be converted again for every search. */
    record Name(String text, String lowerCase) {
        Name(String text) {
            this(text, text.toLowerCase(Locale.ROOT));
        }

        boolean contains(String lowerCaseQuery) {
            return JecSearchCompat.containsNormalized(text, lowerCase, lowerCaseQuery);
        }
    }

    private record Names(List<Name> outputs, List<Name> inputs) {
        private static final Names NOT_A_PATTERN = new Names(List.of(), List.of());

        private boolean contain(String lowerCaseQuery, SearchMode mode) {
            return mode.searchesOutputs() && outputs.stream().anyMatch(name -> name.contains(lowerCaseQuery))
                    || mode.searchesInputs() && inputs.stream().anyMatch(name -> name.contains(lowerCaseQuery));
        }
    }

    /** Decoding patterns is slow, so the last used ones are kept. */
    private final Map<AEItemKey, Names> names = new LinkedHashMap<>(256, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<AEItemKey, Names> eldest) {
            return size() > MAX_REMEMBERED_PATTERNS;
        }
    };
    /** Finds the names by the stack itself, which stays the same until the server sends other providers. */
    private final Map<ItemStack, Names> namesByStack = new WeakHashMap<>();

    /** Has to be called after the language may have changed. */
    void clear() {
        names.clear();
        namesByStack.clear();
    }

    boolean matches(ItemStack pattern, String lowerCaseQuery, SearchMode mode) {
        var level = Minecraft.getInstance().level;
        var found = level == null ? Names.NOT_A_PATTERN : namesByStack.computeIfAbsent(pattern, stack -> {
            var key = AEItemKey.of(stack);
            return key == null ? namesIn(stack, level) : names.computeIfAbsent(key, ignored -> namesIn(stack, level));
        });
        return found == Names.NOT_A_PATTERN
                ? JecSearchCompat.contains(pattern.getHoverName().getString(), lowerCaseQuery)
                : found.contain(lowerCaseQuery, mode);
    }

    private static Names namesIn(ItemStack pattern, Level level) {
        var details = PatternDetailsHelper.decodePattern(pattern, level);
        if (details == null) {
            return Names.NOT_A_PATTERN;
        }
        List<Name> outputs = new ArrayList<>();
        for (var output : details.getOutputs()) {
            outputs.add(new Name(output.what().getDisplayName().getString()));
        }
        List<Name> inputs = new ArrayList<>();
        for (var input : details.getInputs()) {
            for (var candidate : input.getPossibleInputs()) {
                inputs.add(new Name(candidate.what().getDisplayName().getString()));
            }
        }
        return new Names(List.copyOf(outputs), List.copyOf(inputs));
    }
}
