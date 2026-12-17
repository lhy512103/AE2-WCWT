package com.lhy.wcwt.client;

import com.lhy.wcwt.compat.extendedae.ExtendedAePresence;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.lhy.wcwt.network.PatternManagementUploadSettingPacket;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.function.Supplier;

/** What the list of pattern providers shows. The terminal remembers it on the server. */
final class ProviderListSettings {
    enum DisplayMode {
        ALL("all"),
        VISIBLE("visible"),
        NOT_FULL("not_full"),
        WITH_PATTERNS("with_patterns");

        private final String key;

        DisplayMode(String key) {
            this.key = key;
        }

        Component text() {
            return Component.translatable("gui.wcwt.pattern_management.display_mode." + key);
        }

        DisplayMode next() {
            return values()[(ordinal() + 1) % values().length];
        }

        private static DisplayMode of(int ordinal) {
            return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : VISIBLE;
        }
    }

    enum SearchMode {
        OUT("out", "01"),
        IN("in", "02"),
        IN_OUT("in_out", "03");

        private final String key;
        private final String extendedAeKey;

        SearchMode(String key, String extendedAeKey) {
            this.key = key;
            this.extendedAeKey = extendedAeKey;
        }

        Component text() {
            // ExtendedAE has the same setting and is translated into more languages.
            return Component.translatable(ExtendedAePresence.available()
                    ? "gui.extendedae.ex_pattern_access_terminal.search_mode." + extendedAeKey
                    : "gui.wcwt.pattern_management.search_mode." + key);
        }

        boolean searchesInputs() {
            return this != OUT;
        }

        boolean searchesOutputs() {
            return this != IN;
        }

        SearchMode next() {
            return values()[(ordinal() + 1) % values().length];
        }

        private static SearchMode of(int ordinal) {
            return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : IN_OUT;
        }
    }

    /** A value the player can change here. Until the server confirms it, the player's choice counts. */
    private static final class Setting<T> {
        private final Supplier<T> synced;
        private T value;
        private boolean unconfirmed;

        private Setting(Supplier<T> synced) {
            this.synced = synced;
            this.value = synced.get();
        }

        private void change(T newValue) {
            value = newValue;
            unconfirmed = true;
        }

        /** Returns whether the value changed. */
        private boolean update() {
            T current = synced.get();
            boolean same = current.equals(value);
            if (same) {
                unconfirmed = false;
            } else if (!unconfirmed) {
                value = current;
                return true;
            }
            return false;
        }
    }

    private final Setting<DisplayMode> displayMode;
    private final Setting<SearchMode> searchMode;
    private final Setting<Boolean> showSlots;
    private final Setting<Boolean> upload;

    ProviderListSettings(WirelessComprehensiveWorkTerminalMenu menu) {
        displayMode = new Setting<>(() -> DisplayMode.of(menu.getPatternManagementDisplayMode()));
        searchMode = new Setting<>(() -> SearchMode.of(menu.getPatternManagementSearchMode()));
        showSlots = new Setting<>(menu::isPatternManagementShowSlots);
        upload = new Setting<>(menu::isPatternManagementUploadEnabled);
    }

    DisplayMode displayMode() {
        return displayMode.value;
    }

    SearchMode searchMode() {
        return searchMode.value;
    }

    boolean showsSlots() {
        return showSlots.value;
    }

    /** Whether new patterns go straight into a provider. */
    boolean uploads() {
        return upload.value;
    }

    void nextDisplayMode() {
        displayMode.change(displayMode.value.next());
        send();
    }

    void nextSearchMode() {
        searchMode.change(searchMode.value.next());
        send();
    }

    void toggleSlots() {
        showSlots.change(!showSlots.value);
        send();
    }

    void toggleUpload() {
        upload.change(!upload.value);
        send();
    }

    /** Takes over what the server sent. Returns whether the list looks different now. */
    boolean update() {
        upload.update();
        return displayMode.update() | searchMode.update() | showSlots.update();
    }

    private void send() {
        PacketDistributor.sendToServer(new PatternManagementUploadSettingPacket(
                uploads(), displayMode().ordinal(), showsSlots(), searchMode().ordinal()));
    }
}
