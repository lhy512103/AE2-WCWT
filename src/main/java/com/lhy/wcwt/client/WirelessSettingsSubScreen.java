package com.lhy.wcwt.client;

import appeng.client.gui.AESubScreen;
import appeng.client.gui.Icon;
import appeng.client.gui.style.PaletteColor;
import appeng.client.gui.widgets.AECheckbox;
import appeng.client.gui.widgets.TabButton;
import appeng.menu.SlotSemantics;
import com.lhy.wcwt.compat.reflect.WcwtMagnetReflect;
import com.lhy.wcwt.config.WcwtClientConfig;
import com.lhy.wcwt.helpers.WcwtWirelessFeatures;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.lhy.wcwt.network.WirelessSettingsPacket;
import de.mari_023.ae2wtlib.api.AE2wtlibComponents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** The settings of the terminal that AE2WTLib offers, and the client settings of this mod. */
final class WirelessSettingsSubScreen
        extends AESubScreen<WirelessComprehensiveWorkTerminalMenu, WirelessComprehensiveWorkTerminalScreen> {
    private static final int WIDTH = 200;
    private static final int PAD_X = 10;
    private static final int CONTENT_TOP = 25;
    private static final int ROW_GAP = 2;
    private static final int SECTION_GAP = 6;
    private static final int HEADER_H = 12;
    private static final int BOTTOM_PAD = 8;
    private static final int CHECK_H = 14;

    private final AECheckbox pickBlock = widgets.addCheckbox("pickBlock",
            Component.translatable("gui.ae2wtlib.pick_block.text"), this::changeVisibility);
    private final AECheckbox craftIfMissing = widgets.addCheckbox("craftIfMissing",
            Component.translatable("gui.ae2wtlib.craft_if_missing.text"), this::save);
    private final AECheckbox restock = widgets.addCheckbox("restock",
            Component.translatable("gui.ae2wtlib.restock.text"), this::save);
    private final AECheckbox magnet = widgets.addCheckbox("magnet",
            Component.translatable("gui.ae2wtlib.magnet.text"), this::save);
    private final AECheckbox pickupToME = widgets.addCheckbox("pickupToME",
            Component.translatable("gui.ae2wtlib.pickup_to_me.text"), this::save);
    private final AECheckbox patternUploadFailFallbackToEditor = widgets.addCheckbox(
            "patternUploadFailFallbackToEditor",
            Component.translatable("wcwt.config.patternUploadFailFallbackToEditor"),
            this::saveClientSettings);
    private final AECheckbox autoFillPatternProviderSearchOnRecipeTransfer = widgets.addCheckbox(
            "autoFillPatternProviderSearchOnRecipeTransfer",
            Component.translatable("wcwt.config.autoFillPatternProviderSearchOnRecipeTransfer"),
            this::saveClientSettings);
    private final AECheckbox patternMultiplierApplyToEditorProcessing = widgets.addCheckbox(
            "patternMultiplierApplyToEditorProcessing",
            Component.translatable("wcwt.config.patternMultiplierApplyToEditorProcessing"),
            this::saveClientSettings);
    private final AECheckbox autoSwitchManualWorkspaceOnRecipeTransfer = widgets.addCheckbox(
            "autoSwitchManualWorkspaceOnRecipeTransfer",
            Component.translatable("wcwt.config.autoSwitchManualWorkspaceOnRecipeTransfer"),
            this::saveClientSettings);
    private final AECheckbox expandToolkitInManagementArea = widgets.addCheckbox(
            "expandToolkitInManagementArea",
            Component.translatable("wcwt.config.expandToolkitInManagementArea"),
            this::saveClientSettings);
    private final AECheckbox showToolkitHotbars = widgets.addCheckbox(
            "showToolkitHotbars",
            Component.translatable("wcwt.config.showToolkitHotbars"),
            this::saveClientSettings);
    private int magnetTitleY = 73;
    private int otherTitleY = 114;

    WirelessSettingsSubScreen(WirelessComprehensiveWorkTerminalScreen parent) {
        super(parent, "/screens/wcwt/wireless_terminal_settings.json");
        widgets.add("back", new TabButton(Icon.BACK, getMenu().getHost().getMainMenuIcon().getHoverName(),
                btn -> returnToParent()));

        ItemStack stack = stack();
        pickBlock.setSelected(stack.getOrDefault(AE2wtlibComponents.PICK_BLOCK, false));
        craftIfMissing.setSelected(stack.getOrDefault(AE2wtlibComponents.CRAFT_IF_MISSING, false));
        craftIfMissing.active = pickBlock.isSelected();
        restock.setSelected(stack.getOrDefault(AE2wtlibComponents.RESTOCK, false));
        magnet.setSelected(WcwtMagnetReflect.readSetting(stack, "magnet"));
        pickupToME.setSelected(WcwtMagnetReflect.readSetting(stack, "pickupToME"));
        patternUploadFailFallbackToEditor.setSelected(WcwtClientConfig.patternUploadFailFallbackToEditor());
        autoFillPatternProviderSearchOnRecipeTransfer
                .setSelected(WcwtClientConfig.autoFillPatternProviderSearchOnRecipeTransfer());
        patternMultiplierApplyToEditorProcessing
                .setSelected(WcwtClientConfig.patternMultiplierApplyToEditorProcessing());
        autoSwitchManualWorkspaceOnRecipeTransfer
                .setSelected(WcwtClientConfig.autoSwitchManualWorkspaceOnRecipeTransfer());
        expandToolkitInManagementArea.setSelected(WcwtClientConfig.expandToolkitInManagementArea());
        showToolkitHotbars.setSelected(WcwtClientConfig.showToolkitHotbars());
        refreshMagnetSettingsAvailability(stack);
    }

    private void refreshMagnetSettingsAvailability(ItemStack terminal) {
        boolean hasMagnetCard = WcwtWirelessFeatures.hasMagnetCardInstalled(terminal);
        magnet.active = hasMagnetCard;
        pickupToME.active = hasMagnetCard;
    }

    @Override
    protected void init() {
        resizeToContent();
        super.init();
        layoutSettings(true);
        setSlotsHidden(SlotSemantics.TOOLBOX, true);
        refreshMagnetSettingsAvailability(stack());
    }

    @Override
    public void drawFG(GuiGraphics guiGraphics, int offsetX, int offsetY, int mouseX, int mouseY) {
        int color = getStyle().getColor(PaletteColor.DEFAULT_TEXT_COLOR).toARGB();
        guiGraphics.drawString(font, Component.translatable("gui.ae2wtlib.magnet_settings_title"),
                8, magnetTitleY, color, false);
        guiGraphics.drawString(font, Component.translatable("gui.wcwt.wireless_settings.other_settings_title"),
                8, otherTitleY, color, false);
    }

    private void resizeToContent() {
        int height = layoutSettings(false);
        imageWidth = WIDTH;
        imageHeight = height;
        var generated = getStyle().getGeneratedBackground();
        if (generated != null) {
            generated.setWidth(WIDTH);
            generated.setHeight(height);
        }
    }

    private int layoutSettings(boolean apply) {
        int checkWidth = WIDTH - PAD_X * 2;
        int x = (apply ? leftPos : 0) + PAD_X;
        int y = CONTENT_TOP;
        y = placeCheckbox(pickBlock, x, y, checkWidth, apply);
        y = placeCheckbox(craftIfMissing, x, y, checkWidth, apply);
        y = placeCheckbox(restock, x, y, checkWidth, apply);
        y += SECTION_GAP;
        magnetTitleY = y;
        y += HEADER_H;
        y = placeCheckbox(magnet, x, y, checkWidth, apply);
        y = placeCheckbox(pickupToME, x, y, checkWidth, apply);
        y += SECTION_GAP;
        otherTitleY = y;
        y += HEADER_H;
        y = placeCheckbox(patternUploadFailFallbackToEditor, x, y, checkWidth, apply);
        y = placeCheckbox(autoFillPatternProviderSearchOnRecipeTransfer, x, y, checkWidth, apply);
        y = placeCheckbox(patternMultiplierApplyToEditorProcessing, x, y, checkWidth, apply);
        y = placeCheckbox(autoSwitchManualWorkspaceOnRecipeTransfer, x, y, checkWidth, apply);
        y = placeCheckbox(expandToolkitInManagementArea, x, y, checkWidth, apply);
        y = placeCheckbox(showToolkitHotbars, x, y, checkWidth, apply);
        return y + BOTTOM_PAD;
    }

    private int placeCheckbox(AECheckbox box, int x, int y, int width, boolean apply) {
        int height = checkboxRowHeight(box, width);
        if (apply) {
            box.setX(x);
            box.setY(topPos + y);
            box.setWidth(width);
            box.setHeight(height);
        }
        return y + height + ROW_GAP;
    }

    private static int checkboxRowHeight(AECheckbox box, int width) {
        int lines = Minecraft.getInstance().font.split(box.getMessage(), Math.max(1, width - 22)).size();
        return lines <= 1 ? CHECK_H : 2 + lines * 9;
    }

    private ItemStack stack() {
        return getMenu().getMenuHost().getItemStack();
    }

    private void changeVisibility() {
        craftIfMissing.active = pickBlock.isSelected();
        save();
    }

    private void save() {
        PacketDistributor.sendToServer(new WirelessSettingsPacket(
                pickBlock.isSelected(), restock.isSelected(), magnet.isSelected(), pickupToME.isSelected(),
                craftIfMissing.isSelected()));
    }

    private void saveClientSettings() {
        WcwtClientConfig.PATTERN_UPLOAD_FAIL_FALLBACK_TO_EDITOR
                .set(patternUploadFailFallbackToEditor.isSelected());
        WcwtClientConfig.AUTO_FILL_PATTERN_PROVIDER_SEARCH_ON_RECIPE_TRANSFER
                .set(autoFillPatternProviderSearchOnRecipeTransfer.isSelected());
        WcwtClientConfig.PATTERN_MULTIPLIER_APPLY_TO_EDITOR_PROCESSING
                .set(patternMultiplierApplyToEditorProcessing.isSelected());
        WcwtClientConfig.AUTO_SWITCH_MANUAL_WORKSPACE_ON_RECIPE_TRANSFER
                .set(autoSwitchManualWorkspaceOnRecipeTransfer.isSelected());
        WcwtClientConfig.EXPAND_TOOLKIT_IN_MANAGEMENT_AREA
                .set(expandToolkitInManagementArea.isSelected());
        WcwtClientConfig.SHOW_TOOLKIT_HOTBARS
                .set(showToolkitHotbars.isSelected());
        WcwtClientConfig.SPEC.save();
    }
}
