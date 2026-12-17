package com.lhy.wcwt.client;

import appeng.api.config.ActionItems;
import appeng.api.stacks.GenericStack;
import appeng.client.gui.Icon;
import appeng.client.gui.widgets.ActionButton;
import appeng.client.gui.widgets.Scrollbar;
import appeng.client.gui.widgets.TabButton;
import appeng.client.gui.widgets.ToggleButton;
import appeng.core.localization.ButtonToolTips;
import appeng.core.network.serverbound.InventoryActionPacket;
import appeng.helpers.InventoryAction;
import appeng.menu.SlotSemantics;
import appeng.parts.encoding.EncodingMode;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.client.gui.panels.ExtendedPanelLayout.Rect;
import com.lhy.wcwt.client.gui.widgets.EncodePatternButton;
import com.lhy.wcwt.client.gui.widgets.PatternMultiplierButton;
import com.lhy.wcwt.client.gui.widgets.WcwtProcessingMaterialsMergeButton;
import com.lhy.wcwt.compat.ExtendedAePlusUploadCompat;
import com.lhy.wcwt.compat.plus.PlusAutoUploadSettingsClient;
import com.lhy.wcwt.compat.plus.PlusMappingClient;
import com.lhy.wcwt.compat.plus.PlusPresence;
import com.lhy.wcwt.config.WcwtClientConfig;
import com.lhy.wcwt.menu.WcwtSlotSemantics;
import com.lhy.wcwt.network.CycleProcessingOutputPacket;
import com.lhy.wcwt.network.EncodePatternPacket;
import com.lhy.wcwt.network.PatternEncodingOptionPacket;
import com.lhy.wcwt.network.PatternMultiplierPacket;
import com.lhy.wcwt.network.StonecuttingRecipeSelectionPacket;
import com.lhy.wcwt.pattern.PatternMultiplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** The area where patterns are made, with its tabs and buttons. */
final class PatternEncodingView extends TerminalSection {
    private static final boolean DEBUG = Boolean.getBoolean("wcwt.debug.patternUpload");
    private static final ResourceLocation BACKGROUNDS =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/pattern_modes.png");
    private static final int WIDTH = 124;
    private static final int HEIGHT = 66;
    private static final int PROCESSING_ROWS = 3;
    /** The outputs are further left in the collapsed terminal, to make room for a column of multipliers. */
    private static final int COLLAPSED_OUTPUT_OFFSET = -4;
    /** One column on each side of the outputs. */
    private static final List<PatternMultiplier> COLLAPSED_MULTIPLIERS = List.of(
            PatternMultiplier.EQUALS_1, PatternMultiplier.DIVIDE_2, PatternMultiplier.DIVIDE_3, PatternMultiplier.DIVIDE_5,
            PatternMultiplier.SWAP, PatternMultiplier.TIMES_2, PatternMultiplier.TIMES_3, PatternMultiplier.TIMES_5);

    private final Map<EncodingMode, TabButton> tabs = new EnumMap<>(EncodingMode.class);
    private final Scrollbar processingScrollbar;
    private final StonecuttingRecipeGrid stonecutting;
    private final ActionButton encodeButton;
    private final ActionButton clearButton;
    private final WcwtProcessingMaterialsMergeButton mergeButton;
    private final ToggleButton itemSubstitution;
    private final ToggleButton fluidSubstitution;
    private final ActionButton cycleOutputButton;
    private final List<PatternMultiplierButton> collapsedMultipliers = new ArrayList<>();
    private @Nullable EncodingMode previewedMode;

    PatternEncodingView(WirelessComprehensiveWorkTerminalScreen screen) {
        super(screen);
        processingScrollbar = screen.addScrollbar("processingPatternModeScrollbar");
        stonecutting = new StonecuttingRecipeGrid(screen, "stonecuttingPatternModeScrollbar", 20, 22);

        encodeButton = new EncodePatternButton(this::encode);
        encodeButton.setMessage(Component.translatable("gui.tooltips.ae2.Encode"));
        screen.addStyledWidget("wcwtEncodePattern", encodeButton);
        clearButton = smallButton("wcwtPatternClearPattern", ActionItems.S_CLOSE,
                () -> sendOption(PatternEncodingOptionPacket.ACTION_CLEAR, false));
        mergeButton = new WcwtProcessingMaterialsMergeButton(
                Component.translatable("gui.wcwt.processing_merge.on"),
                Component.translatable("gui.wcwt.processing_merge.desc.on"),
                Component.translatable("gui.wcwt.processing_merge.off"),
                Component.translatable("gui.wcwt.processing_merge.desc.off"),
                button -> sendOption(PatternEncodingOptionPacket.ACTION_PROCESSING_MERGE_MATERIALS,
                        !menu.isProcessingMaterialsMerge()));
        screen.addStyledWidget("wcwtPatternMergeMaterials", mergeButton);
        itemSubstitution = itemSubstitutionButton(
                enabled -> sendOption(PatternEncodingOptionPacket.ACTION_SUBSTITUTE, enabled));
        screen.addStyledWidget("wcwtPatternSubstitutions", itemSubstitution);
        fluidSubstitution = fluidSubstitutionButton(
                enabled -> sendOption(PatternEncodingOptionPacket.ACTION_FLUID_SUBSTITUTE, enabled));
        screen.addStyledWidget("wcwtPatternFluidSubstitutions", fluidSubstitution);
        cycleOutputButton = smallButton("processingCycleOutput", ActionItems.S_CYCLE_PROCESSING_OUTPUT, () -> {
            menu.cycleProcessingOutput();
            PacketDistributor.sendToServer(new CycleProcessingOutputPacket());
        });

        addTab(EncodingMode.CRAFTING, "modeTabButton0", Icon.TAB_CRAFTING, "gui.ae2.CraftingPattern");
        addTab(EncodingMode.PROCESSING, "modeTabButton1", Icon.TAB_PROCESSING, "gui.ae2.ProcessingPattern");
        addTab(EncodingMode.SMITHING_TABLE, "modeTabButton2", Icon.TAB_SMITHING, "gui.ae2.SmithingTablePattern");
        addTab(EncodingMode.STONECUTTING, "modeTabButton3", Icon.TAB_STONECUTTING, "gui.ae2.StonecuttingPattern");
        addMultipliers();
    }

    private ActionButton smallButton(String id, ActionItems action, Runnable onPress) {
        var button = new ActionButton(action, onPress);
        button.setHalfSize(true);
        button.setDisableBackground(true);
        screen.addStyledWidget(id, button);
        return button;
    }

    static ToggleButton itemSubstitutionButton(ToggleButton.Listener listener) {
        var button = new ToggleButton(Icon.S_SUBSTITUTION_ENABLED, Icon.S_SUBSTITUTION_DISABLED, listener);
        button.setHalfSize(true);
        button.setDisableBackground(true);
        button.setTooltipOn(List.of(ButtonToolTips.SubstitutionsOn.text(),
                ButtonToolTips.SubstitutionsDescEnabled.text()));
        button.setTooltipOff(List.of(ButtonToolTips.SubstitutionsOff.text(),
                ButtonToolTips.SubstitutionsDescDisabled.text()));
        return button;
    }

    static ToggleButton fluidSubstitutionButton(ToggleButton.Listener listener) {
        var button = new ToggleButton(Icon.S_FLUID_SUBSTITUTION_ENABLED, Icon.S_FLUID_SUBSTITUTION_DISABLED, listener);
        button.setHalfSize(true);
        button.setDisableBackground(true);
        button.setTooltipOn(List.of(ButtonToolTips.FluidSubstitutions.text(),
                ButtonToolTips.FluidSubstitutionsDescEnabled.text()));
        button.setTooltipOff(List.of(ButtonToolTips.FluidSubstitutions.text(),
                ButtonToolTips.FluidSubstitutionsDescDisabled.text()));
        return button;
    }

    private static void sendOption(int option, boolean value) {
        PacketDistributor.sendToServer(new PatternEncodingOptionPacket(option, value));
    }

    private void addTab(EncodingMode mode, String id, Icon icon, String name) {
        var tab = new TabButton(icon, Component.translatable(name), button -> {
            menu.setPatternEncodingMode(mode);
            updateTabs();
        });
        tab.setStyle(TabButton.Style.HORIZONTAL);
        tabs.put(mode, tab);
        screen.addStyledWidget(id, tab);
    }

    private void addMultipliers() {
        var types = PatternMultiplier.values();
        for (int i = 0; i < types.length; i++) {
            var type = types[i];
            var button = new PatternMultiplierButton(type, ignored -> PacketDistributor.sendToServer(
                    new PatternMultiplierPacket(type, WcwtClientConfig.patternMultiplierApplyToEditorProcessing())));
            setVisible(button, !screen.isCollapsed());
            screen.addStyledWidget("Double_button" + i, button);
        }
        if (screen.isCollapsed()) {
            for (var type : COLLAPSED_MULTIPLIERS) {
                collapsedMultipliers.add(new PatternMultiplierButton(type, 8, 8,
                        ignored -> PacketDistributor.sendToServer(new PatternMultiplierPacket(type, true))));
            }
        }
    }

    /** Adds the buttons that the layout file does not know. */
    void init() {
        for (var button : collapsedMultipliers) {
            setVisible(button, false);
            screen.addSectionWidget(button);
        }
    }

    EncodingMode mode() {
        return menu.getPatternEncodingMode();
    }

    AbstractWidget tab(EncodingMode mode) {
        return tabs.get(mode);
    }

    AbstractWidget encodeButton() {
        return encodeButton;
    }

    /** The small buttons next to the slots. */
    Collection<AbstractWidget> optionButtons() {
        return List.of(clearButton, mergeButton, cycleOutputButton, itemSubstitution, fluidSubstitution);
    }

    private Rect inputs() {
        return slot("PROCESSING_INPUTS", 192, 216);
    }

    private Rect outputs() {
        return slot("PROCESSING_OUTPUTS", 277, 216);
    }

    private Rect area() {
        var inputs = inputs();
        return new Rect(inputs.left() - 16, inputs.top() - 7, WIDTH, HEIGHT);
    }

    /** Has to be called once per frame. */
    void update() {
        updateTabs();
        updatePreview();
        updateSlots();
        updateStonecutting();
        updateOptionButtons();
        updateCollapsedMultipliers();
    }

    private void updateTabs() {
        tabs.forEach((mode, tab) -> tab.setSelected(mode == mode()));
    }

    /** Looking at all slots to find out whether they changed is too much work for every frame. */
    private void updatePreview() {
        if (screen.isFirstFrameOfTick() || previewedMode != mode()) {
            previewedMode = mode();
            menu.updatePatternPreviewIfInputsChanged(previewedMode);
        }
    }

    private void updateSlots() {
        var mode = mode();
        var inputs = inputs();
        var outputs = outputs();
        int x = inputs.left();
        int y = inputs.top();

        boolean processing = mode == EncodingMode.PROCESSING;
        var inputSlots = menu.getSlots(WcwtSlotSemantics.WCWT_PATTERN_PROCESSING_INPUTS);
        int hiddenRows = Math.max(0, inputSlots.size() / 3 - PROCESSING_ROWS);
        processingScrollbar.setRange(0, hiddenRows, PROCESSING_ROWS);
        processingScrollbar.setVisible(processing && hiddenRows > 0);
        int scroll = processingScrollbar.getCurrentScroll();
        placeRows(inputSlots, processing, x, y, 3, PROCESSING_ROWS, scroll);
        placeRows(menu.getSlots(WcwtSlotSemantics.WCWT_PATTERN_PROCESSING_OUTPUTS), processing,
                outputs.left() + (screen.isCollapsed() ? COLLAPSED_OUTPUT_OFFSET : 0), outputs.top(),
                1, PROCESSING_ROWS, scroll);

        boolean crafting = mode == EncodingMode.CRAFTING;
        place(WcwtSlotSemantics.WCWT_PATTERN_CRAFTING_GRID, crafting, x - 9, y, 3);

        boolean smithing = mode == EncodingMode.SMITHING_TABLE;
        place(WcwtSlotSemantics.WCWT_PATTERN_SMITHING_TEMPLATE, smithing, x - 9, y + 18, 1);
        place(WcwtSlotSemantics.WCWT_PATTERN_SMITHING_BASE, smithing, x + 9, y + 18, 1);
        place(WcwtSlotSemantics.WCWT_PATTERN_SMITHING_ADDITION, smithing, x + 27, y + 18, 1);

        place(WcwtSlotSemantics.WCWT_PATTERN_STONECUTTING_INPUT, mode == EncodingMode.STONECUTTING, x - 9, y + 18, 1);

        place(WcwtSlotSemantics.WCWT_PATTERN_PREVIEW, crafting || smithing, crafting
                ? widget("pattern_crafting_result_slot", 274, 198, 18, 18)
                : new Rect(outputs.left(), y + 18, 18, 18));
        place(SlotSemantics.ENCODED_PATTERN, true, slot("ENCODED_PATTERN", 308, 199));
    }

    private void updateStonecutting() {
        if (mode() != EncodingMode.STONECUTTING) {
            stonecutting.hide();
            return;
        }
        var area = area();
        stonecutting.moveTo(area.left() + 26, area.top() + 12);
        stonecutting.moveScrollbarTo(area.left() + 109, area.top() + 11);
        stonecutting.update(menu.getStonecuttingRecipes(), menu.getStonecuttingRecipeId());
    }

    private void updateOptionButtons() {
        var area = area();
        int x = area.left();
        int y = area.top() + 6;
        boolean collapsed = screen.isCollapsed();
        boolean crafting = false;
        boolean processing = false;
        boolean smithing = false;
        switch (mode()) {
            case CRAFTING -> {
                crafting = true;
                move(clearButton, x + 62, y);
                move(itemSubstitution, x + 72, y);
                move(fluidSubstitution, x + 82, y);
            }
            case PROCESSING -> {
                processing = true;
                move(clearButton, x + 71, y);
                move(mergeButton, x + (collapsed ? 71 : 81), y + (collapsed ? 10 : 0));
                move(cycleOutputButton, x + 90, y);
            }
            case SMITHING_TABLE -> {
                smithing = true;
                move(clearButton, x + 6, y + 8);
                move(itemSubstitution, x + 16, y + 8);
            }
            case STONECUTTING -> {
            }
        }
        setVisible(clearButton, crafting || processing || smithing);
        setVisible(itemSubstitution, crafting || smithing);
        itemSubstitution.setState(menu.isPatternSubstitute());
        setVisible(fluidSubstitution, crafting);
        fluidSubstitution.setState(menu.isPatternFluidSubstitute());
        setVisible(mergeButton, processing);
        mergeButton.setMergeEnabled(menu.isProcessingMaterialsMerge());
        // The collapsed terminal has a multiplier for this.
        setVisible(cycleOutputButton, processing && !collapsed && menu.canCycleProcessingOutputs());
    }

    private void updateCollapsedMultipliers() {
        var outputs = outputs();
        int x = outputs.left() + COLLAPSED_OUTPUT_OFFSET;
        int y = outputs.top() + 4;
        int rows = COLLAPSED_MULTIPLIERS.size() / 2;
        for (int i = 0; i < collapsedMultipliers.size(); i++) {
            var button = collapsedMultipliers.get(i);
            move(button, i < rows ? x - 11 : x + 18, y + i % rows * 13);
            setVisible(button, mode() == EncodingMode.PROCESSING);
        }
    }

    /** Takes the click if it was on a recipe. */
    boolean clicked(double mouseX, double mouseY) {
        var recipe = stonecutting.clicked(mouseX, mouseY);
        if (recipe == null) {
            return false;
        }
        PacketDistributor.sendToServer(new StonecuttingRecipeSelectionPacket(recipe));
        menu.setStonecuttingRecipeId(recipe);
        return true;
    }

    boolean scrolled(double mouseX, double mouseY, double wheel) {
        return isOver(area(), mouseX, mouseY)
                && (scroll(processingScrollbar, mouseX, mouseY, wheel) || stonecutting.scrolled(mouseX, mouseY, wheel));
    }

    /** Asks for another amount of the ingredient or product under the mouse. */
    boolean editAmount(double mouseX, double mouseY) {
        for (var slot : menu.slots) {
            if (menu.canModifyAmountForSlot(slot) && slot.isActive() && screen.isMouseOver(slot, mouseX, mouseY)) {
                var stack = GenericStack.fromItemStack(slot.getItem());
                if (stack == null) {
                    return false;
                }
                screen.switchToScreen(new PatternAmountSubScreen(screen, stack,
                        changed -> PacketDistributor.sendToServer(new InventoryActionPacket(InventoryAction.SET_FILTER,
                                slot.index, GenericStack.wrapInItemStack(changed)))));
                return true;
            }
        }
        return false;
    }

    boolean renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        return stonecutting.renderTooltip(graphics, mouseX, mouseY);
    }

    /** Draws at the position of the terminal on the screen. */
    void renderBackground(GuiGraphics graphics, int mouseX, int mouseY) {
        var area = area();
        int x = screen.getGuiLeft() + area.left();
        int y = screen.getGuiTop() + area.top();
        int u = mode() == EncodingMode.SMITHING_TABLE ? 128 : 0;
        int v = switch (mode()) {
            case CRAFTING -> 0;
            case PROCESSING, SMITHING_TABLE -> 70;
            case STONECUTTING -> 140;
        };
        // There is less room above the area in the collapsed terminal.
        int crop = screen.isCollapsed() ? 2 : 0;
        if (screen.isCollapsed() && mode() == EncodingMode.PROCESSING) {
            // Leaves out a part of the arrow.
            int outputs = 100 + COLLAPSED_OUTPUT_OFFSET;
            blit(graphics, x, y, 0, u, v, outputs, crop);
            blit(graphics, x, y, outputs, u + 100, v, 24, crop);
            blit(graphics, x, y, 120, u + 120, v, 4, crop);
        } else {
            blit(graphics, x, y, 0, u, v, WIDTH, crop);
        }
        stonecutting.render(graphics, mouseX, mouseY);
    }

    private static void blit(GuiGraphics graphics, int x, int y, int offset, int u, int v, int width, int crop) {
        graphics.blit(BACKGROUNDS, x + offset, y + crop, u, v + crop, width, HEIGHT - crop, 256, 256);
    }

    private void encode() {
        // Otherwise, pressing a key would press the button again.
        encodeButton.setFocused(false);
        screen.setFocused(null);
        if (WcwtPracticeClient.inRoom()) {
            PacketDistributor.sendToServer(new EncodePatternPacket(mode(), screen.providers().settings().uploads(),
                    WcwtPracticeClient.state().target(), true));
            return;
        }
        if (PlusPresence.available() && Screen.hasShiftDown()) {
            PlusMappingClient.requestReturnLastPattern();
            return;
        }

        var searchKey = ExtendedAePlusUploadCompat.consumeLastProviderSearchKey();
        boolean hasSearchKey = searchKey != null && !searchKey.isBlank();
        boolean upload = screen.providers().settings().uploads();
        if (hasSearchKey && (upload || WcwtClientConfig.autoFillPatternProviderSearchWhenUploadDisabled())) {
            screen.providers().toolbar().setSearchText(searchKey);
        }
        String target;
        if (hasSearchKey) {
            target = ProviderListView.resolveSearch(searchKey);
        } else {
            target = mode() == EncodingMode.PROCESSING ? "" : ProviderListView.resolveSearch("crafting");
        }

        boolean effectiveUpload = PlusAutoUploadSettingsClient.effectiveUploadEnabled(upload);
        if (DEBUG) {
            WcwtMod.LOGGER.info("WCWT pattern upload debug: mode={}, upload={}, searchKey={}, target={}, field={}",
                    mode(), effectiveUpload, searchKey, target, screen.providers().toolbar().searchText());
        }
        var request = new EncodePatternPacket(mode(), effectiveUpload, target,
                WcwtClientConfig.patternUploadFailFallbackToEditor());
        var connection = Minecraft.getInstance().getConnection();
        if (effectiveUpload && !target.isBlank() && PlusPresence.available()
                && connection != null && connection.hasChannel(EncodePatternPacket.Localized.TYPE)) {
            // The server does not know the language of the player, so it gets the names that fit.
            var matches = screen.providers().namesLike(target, EncodePatternPacket.Localized.MAX_PROVIDER_MATCHES);
            if (!matches.isEmpty()) {
                PacketDistributor.sendToServer(new EncodePatternPacket.Localized(request, matches));
                return;
            }
        }
        PacketDistributor.sendToServer(request);
    }
}
