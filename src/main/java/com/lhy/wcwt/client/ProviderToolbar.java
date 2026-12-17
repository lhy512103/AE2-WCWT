package com.lhy.wcwt.client;

import com.lhy.wcwt.client.gui.WcwtTextRendering;
import com.lhy.wcwt.client.gui.panels.ExtendedPanelLayout.Rect;
import com.lhy.wcwt.client.gui.widgets.WcwtScaledPlaceholderTextField;
import com.lhy.wcwt.compat.ExtendedAePlusUploadCompat;
import com.lhy.wcwt.compat.extendedae.ExtendedAePresence;
import com.lhy.wcwt.compat.plus.PlusMappingClient;
import com.lhy.wcwt.compat.plus.PlusPresence;
import com.lhy.wcwt.network.PatternModePacket;
import com.lhy.wcwt.network.WcwtPracticePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/** The buttons and text fields above the list of pattern providers. */
final class ProviderToolbar extends TerminalSection {
    enum Button {
        ADD_MAPPING("increase_mapping", new Rect(291, 185, 30, 11)),
        RELOAD_MAPPINGS("heavy_load_mapping", new Rect(322, 185, 30, 11)),
        DELETE_MAPPING("delete_mapping", new Rect(291, 196, 30, 11)),
        CANCEL("manage_cancel", new Rect(322, 196, 30, 11)),
        DISPLAY_MODE("manage_display_mode", new Rect(175, 194, 12, 12)),
        SHOW_SLOTS("manage_displays_slots", new Rect(189, 194, 12, 12)),
        // These two ids are swapped in the layout file as well. Resource packs rely on it.
        AUTO_UPLOAD("manage_output_mode", new Rect(203, 194, 12, 12)),
        SEARCH_MODE("automatic_upload", new Rect(217, 194, 12, 12)),
        /** Let all cached patterns accept similar items or fluids. */
        BATCH_ITEMS("pattern_Replace1", new Rect(163, 158, 12, 12)),
        BATCH_FLUIDS("pattern_Replace2", new Rect(163, 176, 12, 12));

        private final String widgetId;
        private final Rect fallback;

        Button(String widgetId, Rect fallback) {
            this.widgetId = widgetId;
            this.fallback = fallback;
        }

        private boolean isOnlyInExpandedTerminal() {
            return this == RELOAD_MAPPINGS || this == BATCH_ITEMS || this == BATCH_FLUIDS;
        }
    }

    private static final ResourceLocation AE2_STATES =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/states.png");
    private static final ResourceLocation AE2_CHECKBOX =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/checkbox.png");
    private static final ResourceLocation EXTENDED_AE_ICONS =
            ResourceLocation.fromNamespaceAndPath("extendedae", "textures/guis/nicons.png");
    private static final ResourceLocation WCWT_STATES =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_states.png");
    private static final int CHECKBOX_SIZE = 14;

    private static final Component ADD = Component.translatable("gui.wcwt.pattern_management.add_mapping");
    private static final Component RELOAD = Component.translatable("gui.wcwt.pattern_management.reload_mapping");
    private static final Component DELETE = Component.translatable("gui.wcwt.pattern_management.delete_mapping");
    private static final Component CANCEL = Component.translatable("gui.wcwt.pattern_management.cancel");
    private static final Component MULTIPLIERS = Component.translatable("gui.wcwt.batch.pattern_multiplier");
    private static final Component ITEM_SUBSTITUTION = Component.translatable("gui.wcwt.batch.item_substitution");
    private static final Component FLUID_SUBSTITUTION = Component.translatable("gui.wcwt.batch.fluid_substitution");

    private final ProviderListView list;
    private final Map<Button, Rect> buttons = new EnumMap<>(Button.class);
    private Rect searchRect = new Rect(230, 185, 60, 12);
    private Rect mappingRect = new Rect(230, 196, 60, 12);
    private @Nullable EditBox searchField;
    private @Nullable EditBox mappingField;
    /** What the fields start with. */
    private String initialSearch = "";
    private String initialMapping = "";
    private boolean batchItems;
    private boolean batchFluids;

    ProviderToolbar(WirelessComprehensiveWorkTerminalScreen screen, ProviderListView list) {
        super(screen);
        this.list = list;
    }

    void copyFrom(ProviderToolbar previous) {
        initialSearch = previous.searchText();
        initialMapping = previous.mappingText();
        batchItems = previous.batchItems;
        batchFluids = previous.batchFluids;
    }

    private void updateLayout() {
        for (var button : Button.values()) {
            if (!(button.isOnlyInExpandedTerminal() && screen.isCollapsed())) {
                buttons.put(button, widget(button.widgetId, button.fallback));
            }
        }
        searchRect = widget("manage_search", searchRect);
        mappingRect = widget("manage_mapping", mappingRect);
    }

    /** Creates the text fields. The screen has just removed the old ones. */
    void init() {
        updateLayout();
        initialSearch = searchText();
        initialMapping = mappingText();
        searchField = createField(searchRect, Component.translatable("gui.wcwt.pattern_management.provider_search"));
        searchField.setValue(initialSearch);
        searchField.setResponder(text -> list.onSearchChanged());
        mappingField = createField(mappingRect, Component.translatable("gui.wcwt.pattern_management.mapping_input"));
        mappingField.setValue(initialMapping);
    }

    private EditBox createField(Rect rect, Component placeholder) {
        int x = screen.getGuiLeft() + rect.left();
        int y = screen.getGuiTop() + rect.top();
        EditBox field;
        if (PlusPresence.available()) {
            field = PlusMappingClient.createTextField(screen.getStyle(), font(), x, y, rect.width(), rect.height(), placeholder);
        } else {
            var scaled = new WcwtScaledPlaceholderTextField(screen.getStyle(), font(), x, y, rect.width(), rect.height());
            scaled.setPlaceholder(placeholder);
            scaled.setBordered(false);
            scaled.setMaxLength(64);
            scaled.setTextColor(0xFFFFFF);
            scaled.setSelectionColor(0xFF000080);
            field = scaled;
        }
        field.setVisible(true);
        screen.addSectionWidget(field);
        return field;
    }

    /** Null if the button is not part of the collapsed terminal. */
    @Nullable
    Rect rect(Button button) {
        return buttons.get(button);
    }

    Rect searchRect() {
        return searchRect;
    }

    Rect mappingRect() {
        return mappingRect;
    }

    String searchText() {
        return searchField != null ? searchField.getValue() : initialSearch;
    }

    void setSearchText(String text) {
        if (searchField != null) {
            searchField.setValue(text);
        } else {
            initialSearch = text;
        }
    }

    String mappingText() {
        return mappingField != null ? mappingField.getValue() : initialMapping;
    }

    void setMappingText(String text) {
        if (mappingField != null) {
            mappingField.setValue(text);
        } else {
            initialMapping = text;
        }
    }

    boolean isSearchFocused() {
        return searchField != null && searchField.isFocused();
    }

    boolean isTyping() {
        return isSearchFocused() || mappingField != null && mappingField.isFocused();
    }

    boolean charTyped(char character, int modifiers) {
        return isSearchFocused() && searchField.charTyped(character, modifiers)
                || mappingField != null && mappingField.isFocused() && mappingField.charTyped(character, modifiers);
    }

    boolean keyPressed(int key, int scanCode, int modifiers) {
        return isSearchFocused() && searchField.keyPressed(key, scanCode, modifiers)
                || mappingField != null && mappingField.isFocused() && mappingField.keyPressed(key, scanCode, modifiers);
    }

    /** Clears the field at the mouse. */
    boolean rightClicked(double mouseX, double mouseY) {
        if (searchField != null && searchField.isMouseOver(mouseX, mouseY)) {
            searchField.setValue("");
            return true;
        }
        if (mappingField != null && mappingField.isMouseOver(mouseX, mouseY)) {
            mappingField.setValue("");
            return true;
        }
        return false;
    }

    private @Nullable Button buttonAt(double mouseX, double mouseY) {
        int x = relativeX(mouseX);
        int y = relativeY(mouseY);
        for (var entry : buttons.entrySet()) {
            if (contains(entry.getValue(), x, y)) {
                return entry.getKey();
            }
        }
        return null;
    }

    boolean clicked(double mouseX, double mouseY) {
        var button = buttonAt(mouseX, mouseY);
        if (button == null) {
            return false;
        }
        if (WcwtPracticeClient.inRoom()) {
            switch (button) {
                case ADD_MAPPING -> {
                    PacketDistributor.sendToServer(new WcwtPracticePacket.Request(WcwtPracticePacket.Action.MAP, false,
                            searchText(), mappingText()));
                    return true;
                }
                // The player's own mappings stay as they are.
                case RELOAD_MAPPINGS, DELETE_MAPPING, CANCEL -> {
                    return true;
                }
                default -> {
                }
            }
        }
        WirelessComprehensiveWorkTerminalScreen.playClick();
        press(button);
        return true;
    }

    private void press(Button button) {
        switch (button) {
            case ADD_MAPPING -> addMapping();
            case RELOAD_MAPPINGS -> {
                ExtendedAePlusUploadCompat.loadRecipeTypeNames();
                list.onSearchChanged();
                tell(Component.translatable("gui.wcwt.pattern_management.mapping_reloaded"));
            }
            case DELETE_MAPPING -> {
                int removed = ExtendedAePlusUploadCompat.removeMappingsByCnValue(mappingText());
                list.onSearchChanged();
                tell(Component.translatable("gui.wcwt.pattern_management.mapping_deleted", removed));
                setMappingText("");
            }
            case CANCEL -> {
                if (PlusPresence.available()) {
                    Minecraft.getInstance().setScreen(PlusMappingClient.openMappingScreen(screen));
                } else {
                    setSearchText("");
                    setMappingText("");
                }
            }
            case DISPLAY_MODE -> {
                list.settings().nextDisplayMode();
                list.rebuild();
            }
            case SHOW_SLOTS -> {
                list.settings().toggleSlots();
                list.rebuild();
            }
            case AUTO_UPLOAD -> list.settings().toggleUpload();
            case SEARCH_MODE -> {
                list.settings().nextSearchMode();
                list.rebuild();
            }
            case BATCH_ITEMS -> {
                batchItems = !batchItems;
                PacketDistributor.sendToServer(new PatternModePacket(
                        PatternModePacket.MODE_PATTERN_ITEM_SUBSTITUTIONS, batchItems));
            }
            case BATCH_FLUIDS -> {
                batchFluids = !batchFluids;
                PacketDistributor.sendToServer(new PatternModePacket(
                        PatternModePacket.MODE_PATTERN_FLUID_SUBSTITUTIONS, batchFluids));
            }
        }
    }

    private void addMapping() {
        String search = searchText().trim();
        String mapping = mappingText().trim();
        boolean added = !search.isEmpty() && !mapping.isEmpty()
                && ExtendedAePlusUploadCompat.addOrUpdateRecipeTypeMapping(search, mapping);
        tell(Component.translatable(added
                ? "gui.wcwt.pattern_management.mapping_added"
                : "gui.wcwt.pattern_management.mapping_failed"));
        if (added) {
            setSearchText(mapping);
        }
        setMappingText("");
    }

    private static void tell(Component message) {
        var player = Minecraft.getInstance().player;
        if (player != null) {
            player.displayClientMessage(message, true);
        }
    }

    @Nullable
    Component tooltip(double mouseX, double mouseY) {
        var button = buttonAt(mouseX, mouseY);
        if (button == null) {
            return null;
        }
        return switch (button) {
            case ADD_MAPPING -> Component.translatable("gui.wcwt.pattern_management.add_mapping.tooltip");
            case RELOAD_MAPPINGS -> Component.translatable("gui.wcwt.pattern_management.reload_mapping.tooltip");
            case DELETE_MAPPING -> Component.translatable("gui.wcwt.pattern_management.delete_mapping.tooltip");
            case CANCEL -> Component.translatable("gui.wcwt.pattern_management.cancel.tooltip");
            case DISPLAY_MODE -> Component.translatable("gui.wcwt.pattern_management.display_mode.tooltip",
                    list.settings().displayMode().text());
            case SHOW_SLOTS -> Component.translatable(list.settings().showsSlots()
                    ? "gui.wcwt.pattern_management.hide_slots"
                    : "gui.wcwt.pattern_management.show_slots");
            case AUTO_UPLOAD -> Component.translatable(list.settings().uploads()
                    ? "gui.wcwt.pattern_management.auto_upload.enabled"
                    : "gui.wcwt.pattern_management.auto_upload.disabled");
            case SEARCH_MODE -> Component.translatable("gui.wcwt.pattern_management.search_mode.tooltip",
                    list.settings().searchMode().text());
            case BATCH_ITEMS -> substitutionTooltip(batchItems);
            case BATCH_FLUIDS -> substitutionTooltip(batchFluids);
        };
    }

    private static Component substitutionTooltip(boolean enabled) {
        return Component.translatable(enabled ? "gui.tooltips.ae2.SubstitutionsOn" : "gui.tooltips.ae2.SubstitutionsOff");
    }

    void render(GuiGraphics graphics, int mouseX, int mouseY) {
        var settings = list.settings();
        var hovered = buttonAt(mouseX, mouseY);
        buttons.forEach((button, rect) -> {
            boolean hover = button == hovered;
            switch (button) {
                case ADD_MAPPING, RELOAD_MAPPINGS, DELETE_MAPPING, CANCEL -> graphics.blit(WCWT_STATES,
                        rect.left(), rect.top(), rect.width(), rect.height(), 128, hover ? 193 : 160, 60, 22, 256, 256);
                case DISPLAY_MODE -> {
                    drawBox(graphics, rect, hover);
                    switch (settings.displayMode()) {
                        case ALL -> drawIcon(graphics, AE2_STATES, 112, 80, rect, hover);
                        case VISIBLE -> drawIcon(graphics, AE2_STATES, 96, 80, rect, hover);
                        case NOT_FULL -> drawIcon(graphics, AE2_STATES, 128, 80, rect, hover);
                        case WITH_PATTERNS -> drawIcon(graphics, WCWT_STATES, 96, 48, rect, hover);
                    }
                }
                case SHOW_SLOTS -> {
                    boolean pressed = hover || !settings.showsSlots();
                    drawBox(graphics, rect, pressed);
                    drawIcon(graphics, AE2_STATES, settings.showsSlots() ? 80 : 64, 80, rect, pressed);
                }
                case AUTO_UPLOAD -> drawRadio(graphics, rect, settings.uploads(), hover, 0);
                case SEARCH_MODE -> {
                    drawBox(graphics, rect, hover);
                    drawSearchMode(graphics, rect, settings.searchMode(), hover);
                }
                case BATCH_ITEMS -> drawRadio(graphics, rect, batchItems, hover, hover || batchItems ? 1 : 0);
                case BATCH_FLUIDS -> drawRadio(graphics, rect, batchFluids, hover, hover || batchFluids ? 1 : 0);
            }
        });
        // Text is only sent to the graphics card once this way.
        graphics.drawManaged(() -> drawTexts(graphics, hovered));
    }

    private void drawTexts(GuiGraphics graphics, @Nullable Button hovered) {
        buttons.forEach((button, rect) -> {
            var text = switch (button) {
                case ADD_MAPPING -> ADD;
                case RELOAD_MAPPINGS -> RELOAD;
                case DELETE_MAPPING -> DELETE;
                case CANCEL -> CANCEL;
                default -> null;
            };
            if (text != null) {
                float scale = WcwtTextRendering.scale(0.75F);
                drawScaled(graphics, text.getString(), rect.left() + rect.width() / 2.0F,
                        rect.top() + (rect.height() - font().lineHeight * scale) / 2.0F + (button == hovered ? 1 : 0),
                        0xFFFFFF, scale);
            }
        });
        if (!screen.isCollapsed()) {
            drawBatchLabels(graphics);
        }
    }

    private void drawBatchLabels(GuiGraphics graphics) {
        int color = WcwtTextRendering.defaultTextColor();
        int bottom = screen.getYSize();
        String multipliers = MULTIPLIERS.getString();
        if (WcwtTextRendering.isEnglish()) {
            drawScaled(graphics, multipliers, 17, bottom - 125, color, WcwtTextRendering.scale(0.75F));
        } else {
            drawVertical(graphics, multipliers, 13, bottom - 136, color, WcwtTextRendering.scale(0.875F));
        }
        WcwtTextRendering.drawString(graphics, font(), ITEM_SUBSTITUTION, 108, bottom - 131, color, false);
        WcwtTextRendering.drawString(graphics, font(), FLUID_SUBSTITUTION, 108, bottom - 113, color, false);
    }

    private static void drawScaled(GuiGraphics graphics, String text, float centerX, float y, int color, float scale) {
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(centerX - font().width(text) * scale / 2.0F, y, 0);
        pose.scale(scale, scale, 1);
        graphics.drawString(font(), text, 0, 0, color, false);
        pose.popPose();
    }

    private static void drawVertical(GuiGraphics graphics, String text, int x, int y, int color, float scale) {
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(scale, scale, 1);
        for (int i = 0; i < text.length(); i++) {
            graphics.drawString(font(), text.substring(i, i + 1), 0, i * 8, color, false);
        }
        pose.popPose();
    }

    private static void drawBox(GuiGraphics graphics, Rect rect, boolean pressed) {
        graphics.blit(AE2_CHECKBOX, rect.left(), rect.top(), rect.width(), rect.height(),
                pressed ? 42 : 28, 0, CHECKBOX_SIZE, CHECKBOX_SIZE, 64, 64);
    }

    private static void drawIcon(GuiGraphics graphics, ResourceLocation texture, int u, int v, Rect rect, boolean pressed) {
        graphics.blit(texture, rect.left(), rect.top() + (pressed ? 1 : 0), rect.width(), rect.height(),
                u, v, 16, 16, 256, 256);
    }

    private static void drawSearchMode(GuiGraphics graphics, Rect rect, ProviderListSettings.SearchMode mode, boolean pressed) {
        int u = switch (mode) {
            case IN -> 0;
            case OUT -> 16;
            case IN_OUT -> 32;
        };
        if (ExtendedAePresence.available()) {
            graphics.blit(EXTENDED_AE_ICONS, rect.left(), rect.top() + (pressed ? 1 : 0), rect.width(), rect.height(),
                    u, 48, 12, 12, 64, 64);
        } else {
            drawIcon(graphics, AE2_STATES, u, 144, rect, pressed);
        }
    }

    private static void drawRadio(GuiGraphics graphics, Rect rect, boolean selected, boolean hover, int offsetY) {
        graphics.blit(AE2_CHECKBOX, rect.left(), rect.top() + offsetY, rect.width(), rect.height(),
                selected || hover ? 42 : 28, selected ? 14 : 0, CHECKBOX_SIZE, CHECKBOX_SIZE, 64, 64);
    }
}
