package com.lhy.wcwt.client;

import appeng.api.stacks.AEKeyType;
import com.lhy.wcwt.client.gui.widgets.KeyTypeFilterButton;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** The buttons above the network items that show only items, only fluids or only everything else. */
final class KeyTypeFilters extends TerminalSection {
    private final Map<Filter, KeyTypeFilterButton> buttons = new EnumMap<>(Filter.class);
    private final Runnable onChange;

    private enum Filter {
        ITEMS("item", "item_display_button"),
        FLUIDS("fluid", "fluid_display_button"),
        OTHERS("other", "no_item_fluid_display_button");

        private final String name;
        private final String widget;

        Filter(String name, String widget) {
            this.name = name;
            this.widget = widget;
        }

        private boolean matches(AEKeyType type) {
            return switch (this) {
                case ITEMS -> type == AEKeyType.items();
                case FLUIDS -> type == AEKeyType.fluids();
                case OTHERS -> !ITEMS.matches(type) && !FLUIDS.matches(type);
            };
        }
    }

    KeyTypeFilters(WirelessComprehensiveWorkTerminalScreen screen, Runnable onChange) {
        super(screen);
        this.onChange = onChange;
        for (var filter : Filter.values()) {
            var button = new KeyTypeFilterButton(filter.name, () -> select(filter));
            buttons.put(filter, button);
            screen.addStyledWidget(filter.widget, button);
        }
    }

    private Set<AEKeyType> all() {
        return menu.getClientKeyTypeSelection().keyTypes().keySet();
    }

    private Set<AEKeyType> selected() {
        return new HashSet<>(menu.getClientKeyTypeSelection().enabledSet());
    }

    private Set<AEKeyType> matching(Filter filter) {
        var types = new HashSet<>(all());
        types.removeIf(type -> !filter.matches(type));
        return types;
    }

    /** Selecting a filter again shows everything. */
    private void select(Filter filter) {
        var all = Set.copyOf(all());
        if (all.isEmpty()) {
            return;
        }
        var matching = matching(filter);
        var shown = matching.isEmpty() || matching.equals(selected()) ? all : matching;
        // One type has to be selected at all times, so the new ones come first.
        shown.forEach(type -> menu.selectKeyType(type, true));
        for (var type : all) {
            if (!shown.contains(type)) {
                menu.selectKeyType(type, false);
            }
        }
        updateButtons();
        onChange.run();
    }

    /** Has to be called once per frame. */
    void update() {
        if (screen.isFirstFrameOfTick()) {
            updateButtons();
        }
    }

    private void updateButtons() {
        var selected = selected();
        buttons.forEach((filter, button) ->
                button.setChecked(!selected.isEmpty() && selected.equals(matching(filter))));
    }
}
