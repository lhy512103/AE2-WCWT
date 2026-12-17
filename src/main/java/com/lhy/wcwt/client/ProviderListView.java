package com.lhy.wcwt.client;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.client.Point;
import appeng.client.gui.widgets.Scrollbar;
import appeng.crafting.pattern.EncodedPatternItem;
import appeng.menu.SlotSemantics;
import com.lhy.wcwt.client.ProviderRows.GroupRow;
import com.lhy.wcwt.client.ProviderRows.Row;
import com.lhy.wcwt.client.ProviderRows.SlotKey;
import com.lhy.wcwt.client.ProviderRows.SlotsRow;
import com.lhy.wcwt.client.gui.WcwtGuiItemBatch;
import com.lhy.wcwt.client.gui.WcwtTextRendering;
import com.lhy.wcwt.client.gui.panels.ExtendedPanelLayout.Rect;
import com.lhy.wcwt.compat.ExtendedAePlusUploadCompat;
import com.lhy.wcwt.compat.extendedae.ExtendedAeHighlight;
import com.lhy.wcwt.compat.extendedae.ExtendedAePresence;
import com.lhy.wcwt.compat.plus.PlusPresence;
import com.lhy.wcwt.config.WcwtClientConfig;
import com.lhy.wcwt.menu.PatternProviderSlot;
import com.lhy.wcwt.menu.WcwtSlotSemantics;
import com.lhy.wcwt.network.PatternManagementActionPacket;
import com.lhy.wcwt.network.PatternManagementActionPacket.Action;
import com.lhy.wcwt.network.PatternProviderListPacket;
import com.lhy.wcwt.network.PatternProviderListPacket.Entry;
import com.lhy.wcwt.network.PatternProviderSlotSyncPacket;
import com.lhy.wcwt.network.PatternProviderSlotSyncPacket.Mapping;
import com.lhy.wcwt.network.WcwtPracticePacket;
import com.lhy.wcwt.practice.WcwtPracticeStep;
import com.lhy.wcwt.util.PatternUploadMetadata;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The list of the pattern providers in the network with the patterns in them. */
final class ProviderListView extends TerminalSection {
    private enum RowButton {
        /** Put the cached patterns into the provider. */
        UPLOAD("manage_upload_pattern", new Rect(285, 2, 14, 15)),
        OPEN("manage_open_ui", new Rect(306, 2, 14, 15)),
        SHOW_IN_WORLD("manage_highlight_provider", new Rect(338, 4, 5, 10));

        private final String widgetId;
        private final Rect fallback;

        RowButton(String widgetId, Rect fallback) {
            this.widgetId = widgetId;
            this.fallback = fallback;
        }
    }

    private record ButtonHit(RowButton button, Entry provider) {
    }

    private record SlotHit(SlotsRow row, int column) {
        private int slot() {
            return row.slots().get(column);
        }
    }

    private static final ResourceLocation AE2_STATES =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/states.png");
    private static final ResourceLocation EXTENDED_AE_ICONS =
            ResourceLocation.fromNamespaceAndPath("extendedae", "textures/guis/nicons.png");
    private static final ResourceLocation WCWT_STATES =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_states.png");
    private static final ResourceLocation SLOT_BACKGROUND =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_management.png");
    private static final ResourceLocation NO_SLOTS_BACKGROUND =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/background1.png");

    private static final long MIN_REQUEST_INTERVAL_MS = 180;
    /** The server stops sending changes unless the client asks again from time to time. */
    private static final long KEEP_ALIVE_MS = 3000;
    private static final long FOCUS_MS = 5000;
    private static final long FOCUS_BLINK_MS = 480;
    private static final long RAINBOW_MS = 4000;

    private static final int ROW_HEIGHT = ProviderRows.ROW_HEIGHT;
    private static final int SLOT_SIZE = 18;
    private static final int ICON_SIZE = 16;
    private static final int GROUP_ICON_SIZE = 8;
    private static final int MAX_NAME_WIDTH = 94;
    /** The mouse wheel also works on the scrollbar next to the list. */
    private static final int SCROLLBAR_SPACE = 16;

    private final ProviderListSettings settings;
    private final PatternSearch patternSearch = new PatternSearch();
    private final ProviderRows rows = new ProviderRows(patternSearch::matches);
    private final ProviderToolbar toolbar;
    private final Scrollbar scrollbar;
    private Rect page = new Rect(176, 210, 160, 72);
    private Rect scrollbarRect = new Rect(343, 210, 12, 72);
    private final Map<RowButton, Rect> rowButtons = new EnumMap<>(RowButton.class);

    /** The search text the rows were built for, see {@link #resolveSearch}. */
    private String shownSearch = "";
    private long selectedProvider = -1;
    private long focusedProvider = -1;
    private int focusedSlot = -1;
    private long focusedUntil;

    private boolean requested;
    private long lastRefresh;
    private long lastRequest;

    private final Map<SlotKey, PatternProviderSlot> shownSlots = new HashMap<>();
    private List<Mapping> sentMappings = List.of();
    private boolean slotsOutdated = true;
    private boolean patternsOutdated;
    private boolean slotsCovered;
    private int slotsScroll;

    private ItemStack lastEncodedPattern = ItemStack.EMPTY;
    private @Nullable WcwtPracticePacket.State lastPracticeState;

    private final WcwtGuiItemBatch itemBatch = new WcwtGuiItemBatch();
    private final ItemStack[] icons = new ItemStack[ProviderRows.COLUMNS];
    private final boolean[] batched = new boolean[ProviderRows.COLUMNS];

    ProviderListView(WirelessComprehensiveWorkTerminalScreen screen) {
        super(screen);
        settings = new ProviderListSettings(menu);
        toolbar = new ProviderToolbar(screen, this);
        scrollbar = screen.addScrollbar("manage_scrollbar");
    }

    /** Takes over what the player sees in another screen of the same terminal. */
    void copyFrom(ProviderListView previous) {
        toolbar.copyFrom(previous.toolbar);
        rows.setProviders(previous.rows.providers());
        selectedProvider = previous.selectedProvider;
        requested = previous.requested;
        lastEncodedPattern = previous.lastEncodedPattern;
        rebuild();
    }

    void init() {
        page = widget("management_page", page);
        scrollbarRect = widget("manage_scrollbar", scrollbarRect);
        for (var button : RowButton.values()) {
            rowButtons.put(button, widget(button.widgetId, button.fallback));
        }
        toolbar.init();
        scrollbar.setHeight(page.height());
        scrollbar.setPosition(new Point(scrollbarRect.left(), scrollbarRect.top()));
        patternSearch.clear();
        rows.namesChanged();
        slotsOutdated = true;
    }

    ProviderListSettings settings() {
        return settings;
    }

    ProviderToolbar toolbar() {
        return toolbar;
    }

    Rect page() {
        return page;
    }

    /** The button that puts cached patterns into the first provider in the list. */
    @Nullable
    Rect firstUploadButton() {
        int y = page.top();
        for (var row : visibleRows()) {
            if (has(row, RowButton.UPLOAD)) {
                return buttonRect(RowButton.UPLOAD, y);
            }
            y += ROW_HEIGHT;
        }
        return null;
    }

    private boolean isCovered() {
        return screen.toolkit().isInProviderArea();
    }

    private List<Row> visibleRows() {
        return rows.visible(scrollbar.getCurrentScroll(), page.height());
    }

    // ---- Keeping the list up to date ----

    /** Called before every frame. */
    void update() {
        takeProviders();
        if (settings.update()) {
            rebuild();
        }
        long now = Util.getMillis();
        if (!requested) {
            refresh();
        } else if (isInUse() && now - lastRequest >= KEEP_ALIVE_MS) {
            lastRequest = now;
            request(false);
        }
        searchForEncodedPattern();
        String transferred = menu.takeTransferredProviderSearchKey();
        if (WcwtPracticeClient.inRoom()) {
            searchForPractice();
        } else if (transferred != null && WcwtClientConfig.autoFillPatternProviderSearchOnRecipeTransfer()
                && (settings.uploads() || WcwtClientConfig.autoFillPatternProviderSearchWhenUploadDisabled())) {
            toolbar.setSearchText(transferred);
        }
        updateScrollbar();
        updateSlots();
    }

    /** Shows the providers the menu has received since the last call. */
    void takeProviders() {
        if (menu.takeProviderUpdate() == null) {
            return;
        }
        rows.setProviders(menu.getClientPatternProviders());
        if (!rows.hasProvider(selectedProvider)) {
            selectedProvider = -1;
        }
        if (!rows.hasProvider(focusedProvider)) {
            focusedProvider = -1;
        }
        patternsOutdated = true;
        rebuild();
    }

    void rebuild() {
        shownSearch = resolveSearch(toolbar.searchText());
        rows.rebuild(shownSearch, settings, WcwtClientConfig.patternManagementAutoCompactEmptySlots());
        slotsOutdated = true;
    }

    void onSearchChanged() {
        rebuild();
        refresh();
    }

    /** Asks the server for changes unless it was asked just now. */
    private void refresh() {
        long now = Util.getMillis();
        if (requested && now - lastRefresh < MIN_REQUEST_INTERVAL_MS) {
            return;
        }
        boolean everything = !requested;
        requested = true;
        lastRefresh = now;
        lastRequest = now;
        request(everything);
    }

    private void request(boolean everything) {
        String search = resolveSearch(toolbar.searchText());
        if (!search.equals(shownSearch)) {
            rebuild();
        }
        var connection = Minecraft.getInstance().getConnection();
        if (!everything && connection != null && connection.hasChannel(PatternProviderListPacket.Refresh.TYPE)) {
            PacketDistributor.sendToServer(new PatternProviderListPacket.Refresh(menu.containerId));
        } else {
            PacketDistributor.sendToServer(new PatternProviderListPacket.Request(true, search));
        }
    }

    private boolean isInUse() {
        return settings.uploads() || toolbar.isSearchFocused() || selectedProvider >= 0
                || !rows.providers().isEmpty() || isCovered();
    }

    /** A search may be a recipe type or an alias that the player has given to a provider. */
    static String resolveSearch(@Nullable String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String search = text.trim();
        if (WcwtPracticeClient.inRoom()) {
            return WcwtPracticeClient.resolveSearch(search);
        }
        String resolved = ExtendedAePlusUploadCompat.resolveProviderSearchKey(search);
        return resolved == null || resolved.isBlank() ? search : resolved.trim();
    }

    /** Searches for the providers that fit the pattern in the output slot. */
    private void searchForEncodedPattern() {
        var slots = menu.getSlots(SlotSemantics.ENCODED_PATTERN);
        var pattern = slots.isEmpty() ? ItemStack.EMPTY : slots.getFirst().getItem();
        if (ItemStack.isSameItemSameComponents(lastEncodedPattern, pattern)) {
            return;
        }
        lastEncodedPattern = pattern.copy();
        String search = PatternUploadMetadata.getProviderSearchText(pattern);
        if (search == null || search.isBlank()) {
            return;
        }
        String current = toolbar.searchText();
        if (!search.equals(current) && !search.equals(resolveSearch(current))) {
            toolbar.setSearchText(search);
        }
        selectOnlyMatch(search.trim());
    }

    private void selectOnlyMatch(String search) {
        var matches = rows.providersNamedLike(search);
        if (matches.isEmpty()) {
            matches = rows.providersNamedLike(resolveSearch(search));
        }
        if (!matches.isEmpty() && matches.stream().map(ProviderRows::nameOf).distinct().count() == 1) {
            selectedProvider = matches.getFirst().providerId();
        }
    }

    private void searchForPractice() {
        var state = WcwtPracticeClient.state();
        if (state.equals(lastPracticeState)) {
            return;
        }
        lastPracticeState = state;
        if (state.search().equals(toolbar.searchText())) {
            onSearchChanged();
        } else {
            toolbar.setSearchText(state.search());
        }
        if (state.step() == WcwtPracticeStep.TRANSFER_AGAIN) {
            toolbar.setMappingText("");
        }
    }

    /** The names of the providers that a pattern with this search may go to. */
    List<Component> namesLike(String search, int limit) {
        return rows.providersNamedLike(search).stream()
                .map(entry -> entry.group().name())
                .distinct()
                .limit(limit)
                .toList();
    }

    private void updateScrollbar() {
        int maxScroll = isCovered() ? 0 : rows.maxScroll(page.height());
        scrollbar.setVisible(maxScroll > 0);
        if (!isCovered()) {
            scrollbar.setRange(0, maxScroll, 1);
        }
    }

    // ---- Slots ----

    /** Moves the slots of the menu to the patterns on screen and tells the server which ones these are. */
    private void updateSlots() {
        int scroll = scrollbar.getCurrentScroll();
        boolean covered = isCovered();
        if (!slotsOutdated && !patternsOutdated && slotsScroll == scroll && slotsCovered == covered) {
            return;
        }
        shownSlots.clear();
        var slots = menu.getSlots(WcwtSlotSemantics.WCWT_PATTERN_PROVIDER);
        List<Mapping> mappings = new ArrayList<>();
        int y = page.top();
        for (var row : covered ? List.<Row>of() : visibleRows()) {
            if (row instanceof SlotsRow slotsRow) {
                for (int column = 0; column < slotsRow.slots().size() && mappings.size() < slots.size(); column++) {
                    int index = mappings.size();
                    var mapping = map(index, slotsRow, column);
                    if (mapping != null && slots.get(index) instanceof PatternProviderSlot slot) {
                        mappings.add(mapping);
                        show(slot, mapping, slotsRow.provider(), column, y);
                    }
                }
            }
            y += ROW_HEIGHT;
        }
        for (var slot : slots.subList(mappings.size(), slots.size())) {
            if (slot instanceof PatternProviderSlot providerSlot) {
                providerSlot.clearMapping();
            }
            hide(slot);
        }
        if (!mappings.equals(sentMappings)) {
            sentMappings = List.copyOf(mappings);
            PacketDistributor.sendToServer(new PatternProviderSlotSyncPacket(menu.containerId, sentMappings));
        }
        slotsOutdated = false;
        patternsOutdated = false;
        slotsScroll = scroll;
        slotsCovered = covered;
    }

    private static @Nullable Mapping map(int index, SlotsRow row, int column) {
        int slot = row.slots().get(column);
        if (slot == ProviderRows.EMPTY_SLOTS) {
            // Patterns that are put there go into the first empty slot.
            slot = firstEmptySlot(row.provider());
        }
        return slot < 0 ? null : new Mapping(index, row.provider().providerId(), slot);
    }

    private void show(PatternProviderSlot slot, Mapping mapping, Entry provider, int column, int rowY) {
        slot.setMapping(mapping.providerId(), mapping.providerSlot());
        var pattern = provider.slots().getOrDefault(mapping.providerSlot(), ItemStack.EMPTY);
        if (patternsOutdated) {
            slot.forceClientDisplayStack(pattern);
        } else {
            // Keeps what the player has just done in this slot.
            slot.setClientDisplayStack(pattern);
        }
        shownSlots.put(new SlotKey(mapping.providerId(), mapping.providerSlot()), slot);
        show(slot, page.left() + column * SLOT_SIZE, rowY + 1);
    }

    private static int firstEmptySlot(Entry provider) {
        for (int slot = 0; slot < provider.inventorySize(); slot++) {
            if (provider.slots().getOrDefault(slot, ItemStack.EMPTY).isEmpty()) {
                return slot;
            }
        }
        return -1;
    }

    private ItemStack patternIn(Entry provider, int slot) {
        var shown = shownSlots.get(new SlotKey(provider.providerId(), slot));
        return shown != null ? shown.getItem() : provider.slots().getOrDefault(slot, ItemStack.EMPTY);
    }

    /** Marks a slot for a moment and scrolls to it. */
    void focus(long provider, int slot) {
        focusedProvider = provider;
        focusedSlot = slot;
        focusedUntil = Util.getMillis() + FOCUS_MS;
        selectedProvider = provider;
        int row = rows.indexOf(provider, slot);
        int scroll = scrollbar.getCurrentScroll();
        if (row >= 0 && (row < scroll || row >= scroll + visibleRows().size())) {
            scrollbar.setCurrentScroll(Math.min(row, rows.maxScroll(page.height())));
        }
    }

    // ---- Mouse ----

    private @Nullable Row rowAt(double mouseX, double mouseY) {
        if (isCovered() || !isOver(page, mouseX, mouseY)) {
            return null;
        }
        var visible = visibleRows();
        int index = (relativeY(mouseY) - page.top()) / ROW_HEIGHT;
        return index < visible.size() ? visible.get(index) : null;
    }

    private @Nullable SlotHit slotAt(double mouseX, double mouseY) {
        if (!(rowAt(mouseX, mouseY) instanceof SlotsRow row)) {
            return null;
        }
        int x = relativeX(mouseX) - page.left();
        int y = relativeY(mouseY) - page.top();
        int column = x / SLOT_SIZE;
        // The slot has a border of one pixel at the top and two at the right.
        if (column >= row.slots().size() || x % SLOT_SIZE >= ICON_SIZE
                || y % ROW_HEIGHT < 1 || y % ROW_HEIGHT > ICON_SIZE) {
            return null;
        }
        return new SlotHit(row, column);
    }

    private boolean has(Row row, RowButton button) {
        return switch (button) {
            case UPLOAD, OPEN -> row instanceof GroupRow;
            case SHOW_IN_WORLD -> ExtendedAePresence.available()
                    && (row instanceof SlotsRow slots ? slots.isFirst() : !settings.showsSlots());
        };
    }

    private Rect buttonRect(RowButton button, int rowY) {
        var rect = rowButtons.getOrDefault(button, button.fallback);
        return new Rect(rect.left(), rowY + rect.top(), rect.width(), rect.height());
    }

    private @Nullable ButtonHit buttonAt(double mouseX, double mouseY) {
        if (isCovered()) {
            return null;
        }
        int y = page.top();
        for (var row : visibleRows()) {
            for (var button : RowButton.values()) {
                if (has(row, button) && isOver(buttonRect(button, y), mouseX, mouseY)) {
                    return new ButtonHit(button, row.provider());
                }
            }
            y += ROW_HEIGHT;
        }
        return null;
    }

    boolean clicked(double mouseX, double mouseY) {
        if (toolbar.clicked(mouseX, mouseY)) {
            return true;
        }
        var hit = buttonAt(mouseX, mouseY);
        if (hit != null) {
            selectedProvider = hit.provider().providerId();
            WirelessComprehensiveWorkTerminalScreen.playClick();
            refresh();
            press(hit.button(), hit.provider());
            return true;
        }
        if (rowAt(mouseX, mouseY) instanceof GroupRow group) {
            selectedProvider = group.provider().providerId();
            return true;
        }
        return false;
    }

    private void press(RowButton button, Entry provider) {
        switch (button) {
            case UPLOAD -> send(Action.UPLOAD_CACHE_SLOT, provider.providerId(), -1,
                    toolbar.searchText(), toolbar.mappingText());
            case OPEN -> {
                toolbar.setMappingText("");
                open(provider);
            }
            case SHOW_IN_WORLD -> showInWorld(provider);
        }
    }

    /** Has to be called before the menu handles a click, which may be on one of the slots. */
    void beforeClick(double mouseX, double mouseY) {
        var hit = slotAt(mouseX, mouseY);
        if (hit != null) {
            selectedProvider = hit.row().provider().providerId();
            updateSlots();
        }
    }

    boolean scrolled(double mouseX, double mouseY, double delta) {
        return !isCovered()
                && isOver(new Rect(page.left(), page.top(), page.width() + SCROLLBAR_SPACE, page.height()), mouseX, mouseY)
                && scroll(scrollbar, mouseX, mouseY, delta);
    }

    /** Puts the pattern under the mouse from the inventory into a provider if the player holds shift. */
    boolean quickInsert(double mouseX, double mouseY) {
        if (!isShiftDown()) {
            return false;
        }
        var slot = menu.slots.stream().filter(candidate -> candidate.container instanceof Inventory
                && candidate.isActive() && screen.isMouseOver(candidate, mouseX, mouseY)).findFirst().orElse(null);
        if (slot == null || !PatternDetailsHelper.isEncodedPattern(slot.getItem())) {
            return false;
        }
        String search = PatternUploadMetadata.getProviderSearchText(slot.getItem());
        send(Action.QUICK_INSERT_FIRST_PROVIDER, quickInsertTarget(), menu.slots.indexOf(slot),
                search == null || search.isBlank() ? toolbar.searchText() : search, "");
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BUNDLE_INSERT, 1.06F));
        return true;
    }

    private static boolean isShiftDown() {
        var minecraft = Minecraft.getInstance();
        long window = minecraft.getWindow().getWindow();
        return minecraft.options.keyShift.isDown()
                || InputConstants.isKeyDown(window, GLFW.GLFW_KEY_LEFT_SHIFT)
                || InputConstants.isKeyDown(window, GLFW.GLFW_KEY_RIGHT_SHIFT);
    }

    /** The last used provider if it is still on screen, otherwise the first one that is. */
    private long quickInsertTarget() {
        var visible = visibleRows().stream().map(row -> row.provider().providerId()).toList();
        if (visible.contains(selectedProvider)) {
            return selectedProvider;
        }
        if (visible.contains(focusedProvider)) {
            return focusedProvider;
        }
        return visible.isEmpty() ? -1 : visible.getFirst();
    }

    private static void send(Action action, long provider, int slot, String search, String mapping) {
        PacketDistributor.sendToServer(new PatternManagementActionPacket(action, provider, slot,
                resolveSearch(search), mapping, WcwtClientConfig.patternManagementShiftQuickEnabled(),
                false, 0, "", -1));
    }

    private void open(Entry provider) {
        var pos = provider.pos();
        var dimension = provider.dimension();
        var face = provider.face();
        boolean hasLocation = pos != null && dimension != null;
        PacketDistributor.sendToServer(new PatternManagementActionPacket(Action.OPEN_PROVIDER_UI,
                provider.providerId(), -1, resolveSearch(toolbar.searchText()), "",
                WcwtClientConfig.patternManagementShiftQuickEnabled(), hasLocation,
                hasLocation ? pos.asLong() : 0, hasLocation ? dimension.location().toString() : "",
                face != null ? face.ordinal() : -1));
    }

    private static void showInWorld(Entry provider) {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        var pos = provider.pos();
        var dimension = provider.dimension();
        if (pos == null || dimension == null) {
            player.displayClientMessage(Component.translatable("gui.wcwt.pattern_management.highlight_missing"), false);
        } else if (!ExtendedAeHighlight.highlight(player, pos, dimension, provider.face())) {
            player.displayClientMessage(Component.translatable("gui.wcwt.pattern_management.highlight_failed"), false);
        } else if (PlusPresence.available()) {
            player.displayClientMessage(
                    Component.translatable("extendedae_plus.message.provider.selected", provider.providerId()), true);
        }
    }

    // ---- Drawing ----

    void render(GuiGraphics graphics, int mouseX, int mouseY) {
        boolean covered = isCovered();
        if (!covered && !settings.showsSlots()) {
            graphics.blit(NO_SLOTS_BACKGROUND, page.left(), page.top(), 0, 0, page.width(), page.height(),
                    page.width(), page.height());
        }
        toolbar.render(graphics, mouseX, mouseY);
        if (covered) {
            return;
        }
        var visible = visibleRows();
        var hovered = slotAt(mouseX, mouseY);
        int y = page.top();
        for (var row : visible) {
            switch (row) {
                case GroupRow group -> renderGroup(graphics, group, y);
                case SlotsRow slots -> renderSlots(graphics, slots, y, hovered);
            }
            for (var button : RowButton.values()) {
                if (has(row, button)) {
                    renderButton(graphics, button, buttonRect(button, y), mouseX, mouseY);
                }
            }
            y += ROW_HEIGHT;
        }
        // Text is only sent to the graphics card once this way.
        graphics.drawManaged(() -> renderNames(graphics, visible));
    }

    private void renderNames(GuiGraphics graphics, List<Row> visible) {
        int color = WcwtTextRendering.defaultTextColor();
        for (int i = 0; i < visible.size(); i++) {
            if (visible.get(i) instanceof GroupRow group) {
                var name = group.group().name();
                int count = group.providers().size();
                var text = count > 1 ? Component.empty().append(name).append(" (" + count + ")") : name;
                graphics.drawString(font(),
                        Language.getInstance().getVisualOrder(font().substrByWidth(text, MAX_NAME_WIDTH)),
                        page.left() + 12, page.top() + i * ROW_HEIGHT + (ROW_HEIGHT - font().lineHeight) / 2,
                        color, false);
            }
        }
    }

    private void renderGroup(GuiGraphics graphics, GroupRow row, int y) {
        if (settings.showsSlots() && row.belongsTo(selectedProvider)) {
            graphics.fill(page.left(), y, page.left() + page.width(), y + ROW_HEIGHT, 0x44FFFFFF);
        }
        var icon = row.group().icon();
        if (icon != null) {
            var pose = graphics.pose();
            pose.pushPose();
            pose.translate(page.left() + 2, y + (ROW_HEIGHT - GROUP_ICON_SIZE) / 2, 0);
            float scale = GROUP_ICON_SIZE / 16.0F;
            pose.scale(scale, scale, 1);
            graphics.renderItem(icon.toStack(), 0, 0);
            pose.popPose();
        }
    }

    private void renderButton(GuiGraphics graphics, RowButton button, Rect rect, int mouseX, int mouseY) {
        if (button == RowButton.SHOW_IN_WORLD) {
            var pose = graphics.pose();
            pose.pushPose();
            pose.translate(0, 0, 3);
            graphics.blit(EXTENDED_AE_ICONS, rect.left(), rect.top(), 5, 10, 48, 32, 6, 11, 64, 64);
            pose.popPose();
            return;
        }
        boolean hover = isOver(rect, mouseX, mouseY);
        graphics.blit(WCWT_STATES, rect.left(), rect.top(), rect.width(), rect.height(),
                hover ? 177 : 161, 0, Math.min(rect.width(), 23), Math.min(rect.height(), 16), 256, 256);
        if (button == RowButton.UPLOAD) {
            renderIcon(graphics, AE2_STATES, 0, 144, 16, 16, rect, hover);
        } else {
            renderIcon(graphics, WCWT_STATES, 52, 5, 8, 7, rect, hover);
        }
    }

    private static void renderIcon(GuiGraphics graphics, ResourceLocation texture, int u, int v,
                                   int iconWidth, int iconHeight, Rect rect, boolean pressed) {
        int width = Math.min(iconWidth, rect.width());
        int height = Math.min(iconHeight, rect.height());
        graphics.blit(texture, rect.left() + (rect.width() - width) / 2,
                rect.top() + (rect.height() - height) / 2 + (pressed ? 1 : 0),
                width, height, u, v, iconWidth, iconHeight, 256, 256);
    }

    private void renderSlots(GuiGraphics graphics, SlotsRow row, int y, @Nullable SlotHit hovered) {
        int right = page.left() + page.width();
        int bottom = page.top() + page.height();
        int columns = Math.min(row.slots().size(), Math.ceilDiv(Math.max(0, page.width()), SLOT_SIZE));
        if (columns <= 0) {
            return;
        }
        // The outermost slots touch the frame of the list.
        int clipTop = y + (y <= page.top() ? 1 : 0);
        int clipBottom = y + SLOT_SIZE - (y + SLOT_SIZE >= bottom ? 1 : 0);
        renderSlotBackgrounds(graphics, columns, right, y, clipTop, clipBottom);

        int iconY = y + 1;
        boolean fitsVertically = iconY >= clipTop && iconY + ICON_SIZE <= clipBottom;
        try {
            for (int column = 0; column < columns; column++) {
                int slot = row.slots().get(column);
                int x = page.left() + column * SLOT_SIZE;
                var icon = slot < 0 ? ItemStack.EMPTY : iconOf(patternIn(row.provider(), slot));
                icons[column] = icon;
                batched[column] = !icon.isEmpty() && fitsVertically && x + ICON_SIZE <= right
                        && itemBatch.add(graphics, icon, x, iconY);
            }
        } finally {
            itemBatch.flush(graphics);
        }

        for (int column = 0; column < columns; column++) {
            int slot = row.slots().get(column);
            int x = page.left() + column * SLOT_SIZE;
            var icon = icons[column];
            if (slot < 0 || !icon.isEmpty()) {
                int left = screen.getGuiLeft();
                int top = screen.getGuiTop();
                graphics.enableScissor(left + x, top + clipTop,
                        left + Math.min(x + SLOT_SIZE, right), top + clipBottom);
                try {
                    if (slot < 0) {
                        renderEmptySlotCount(graphics, row.provider(), x, iconY);
                    } else {
                        if (!batched[column]) {
                            graphics.renderItem(icon, x, iconY);
                        }
                        graphics.renderItemDecorations(font(), icon, x, iconY);
                    }
                } finally {
                    graphics.disableScissor();
                }
            }
            if (hovered != null && hovered.row() == row && hovered.column() == column) {
                renderHovered(graphics, x, iconY);
            }
            if (isSearchResult(row.provider().providerId(), slot)) {
                renderSearchResult(graphics, x, iconY);
            }
            if (isFocused(row.provider().providerId(), slot)) {
                renderFocused(graphics, x, iconY);
            }
        }
    }

    private void renderSlotBackgrounds(GuiGraphics graphics, int columns, int rightEdge, int y, int top, int bottom) {
        RenderSystem.setShaderTexture(0, SLOT_BACKGROUND);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        var matrix = graphics.pose().last().pose();
        var vertices = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        float v0 = (top - y) / 256.0F;
        float v1 = (bottom - y) / 256.0F;
        for (int column = 0; column < columns; column++) {
            int left = page.left() + column * SLOT_SIZE;
            int right = Math.min(left + SLOT_SIZE, rightEdge);
            float u1 = (right - left) / 256.0F;
            vertices.addVertex(matrix, left, top, 0).setUv(0, v0);
            vertices.addVertex(matrix, left, bottom, 0).setUv(0, v1);
            vertices.addVertex(matrix, right, bottom, 0).setUv(u1, v1);
            vertices.addVertex(matrix, right, top, 0).setUv(u1, v0);
        }
        BufferUploader.drawWithShader(vertices.buildOrThrow());
    }

    /** Patterns are shown as what they make. */
    private static ItemStack iconOf(ItemStack pattern) {
        if (pattern.getItem() instanceof EncodedPatternItem<?> item) {
            var output = item.getOutput(pattern);
            if (!output.isEmpty()) {
                return output;
            }
        }
        return pattern;
    }

    private static int emptySlots(Entry provider) {
        return Math.max(0, provider.inventorySize() - provider.slots().size());
    }

    private static void renderEmptySlotCount(GuiGraphics graphics, Entry provider, int x, int y) {
        String count = Integer.toString(emptySlots(provider));
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(x + ICON_SIZE, y - 1, 0);
        pose.scale(0.75F, 0.75F, 1);
        graphics.drawString(font(), count, -font().width(count), 0, 0xFFFFFF, true);
        pose.popPose();
    }

    private static void renderHovered(GuiGraphics graphics, int x, int y) {
        int right = x + ICON_SIZE;
        int bottom = y + ICON_SIZE;
        int color = 0xFFDAFFFF;
        graphics.hLine(x, right, y - 1, color);
        graphics.hLine(x - 1, right, bottom, color);
        graphics.vLine(x - 1, y - 2, bottom, color);
        graphics.vLine(right, y - 2, bottom, color);
        graphics.fillGradient(RenderType.guiOverlay(), x, y, right, bottom, 0x669CD3FF, 0x669CD3FF, 0);
    }

    private boolean isSearchResult(long provider, int slot) {
        return WcwtClientConfig.patternManagementSearchHighlight() && rows.isMatch(provider, slot);
    }

    private static void renderSearchResult(GuiGraphics graphics, int x, int y) {
        int rgb = Mth.hsvToRgb((Util.getMillis() % RAINBOW_MS) / (float) RAINBOW_MS, 1, 1);
        int border = FastColor.ARGB32.color(0xA0, rgb);
        int right = x + ICON_SIZE;
        int bottom = y + ICON_SIZE;
        graphics.fill(x - 1, y - 1, right + 1, y, border);
        graphics.fill(x - 1, bottom, right + 1, bottom + 1, border);
        graphics.fill(x - 1, y, x, bottom, border);
        graphics.fill(right, y, right + 1, bottom, border);
        graphics.fill(x, y, right, bottom, FastColor.ARGB32.color(0x3C, rgb));
    }

    private boolean isFocused(long provider, int slot) {
        return focusedProvider == provider && focusedSlot == slot && Util.getMillis() <= focusedUntil;
    }

    private static void renderFocused(GuiGraphics graphics, int x, int y) {
        boolean bright = (Util.getMillis() / FOCUS_BLINK_MS & 1) == 0;
        int topLeft = bright ? 0xFFBFFFFF : 0xFF78DFFF;
        int bottomRight = bright ? 0xFFFAFFFF : 0xFF4EC7FF;
        int right = x + ICON_SIZE - 1;
        int bottom = y + ICON_SIZE - 1;
        graphics.hLine(x, right, y, topLeft);
        graphics.hLine(x, right, bottom, bottomRight);
        graphics.vLine(x, y, bottom, topLeft);
        graphics.vLine(right, y, bottom, bottomRight);
    }

    /** Returns whether there was anything to say about what is at the mouse. */
    boolean renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        var slot = slotAt(mouseX, mouseY);
        if (slot != null && slot.slot() >= 0) {
            var pattern = patternIn(slot.row().provider(), slot.slot());
            if (!pattern.isEmpty()) {
                graphics.renderTooltip(font(), pattern, mouseX, mouseY);
                return true;
            }
        }
        var text = slot != null && slot.slot() == ProviderRows.EMPTY_SLOTS
                ? Component.translatable("gui.wcwt.pattern_management.hidden_slots", emptySlots(slot.row().provider()))
                : tooltip(mouseX, mouseY);
        if (text == null) {
            return false;
        }
        graphics.renderTooltip(font(), text, mouseX, mouseY);
        return true;
    }

    private @Nullable Component tooltip(double mouseX, double mouseY) {
        var text = toolbar.tooltip(mouseX, mouseY);
        if (text != null) {
            return text;
        }
        var hit = buttonAt(mouseX, mouseY);
        if (hit != null) {
            return switch (hit.button()) {
                case UPLOAD -> Component.translatable("gui.wcwt.pattern_management.upload.tooltip");
                case OPEN -> Component.translatable("gui.wcwt.pattern_management.open_ui.tooltip");
                case SHOW_IN_WORLD -> Component.translatable("gui.extendedae.ex_pattern_access_terminal.tooltip.03");
            };
        }
        return rowAt(mouseX, mouseY) instanceof GroupRow group ? group.group().name() : null;
    }
}
