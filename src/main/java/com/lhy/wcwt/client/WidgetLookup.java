package com.lhy.wcwt.client;

import appeng.client.gui.ICompositeWidget;
import appeng.client.gui.WidgetContainer;
import com.lhy.wcwt.compat.reflect.WcwtReflect;
import net.minecraft.client.gui.components.AbstractWidget;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/** Finds the widgets that AE2 itself added to a screen. */
final class WidgetLookup {
    private WidgetLookup() {
    }

    static @Nullable AbstractWidget widget(WidgetContainer container, String id) {
        return read(container, "widgets").get(id) instanceof AbstractWidget widget ? widget : null;
    }

    /** The larger widgets by id, in the order in which they are drawn. Empty if AE2 changed how it keeps them. */
    @SuppressWarnings("unchecked")
    static Map<String, ICompositeWidget> composites(WidgetContainer container) {
        return (Map<String, ICompositeWidget>) read(container, "compositeWidgets");
    }

    private static Map<?, ?> read(WidgetContainer container, String name) {
        return WcwtReflect.findDeclaredField(WidgetContainer.class, name)
                .flatMap(field -> WcwtReflect.readField(container, field))
                .filter(Map.class::isInstance)
                .<Map<?, ?>>map(value -> (Map<?, ?>) value)
                .orElse(Map.of());
    }
}
