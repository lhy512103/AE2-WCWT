package com.lhy.wcwt.client;

import appeng.client.gui.widgets.ToggleButton;
import appeng.core.network.serverbound.InventoryActionPacket;
import appeng.helpers.InventoryAction;
import appeng.menu.SlotSemantics;
import com.lhy.wcwt.client.gui.WcwtTextRendering;
import com.lhy.wcwt.client.gui.panels.ExtendedPanelLayout.Rect;
import com.lhy.wcwt.client.gui.widgets.IconButton;
import com.lhy.wcwt.client.gui.widgets.ManualModeTabButton;
import com.lhy.wcwt.client.gui.widgets.TransparentEditBox;
import com.lhy.wcwt.menu.ManualWorkspaceMode;
import com.lhy.wcwt.menu.WcwtSlotSemantics;
import com.lhy.wcwt.network.ManualAnvilNamePacket;
import com.lhy.wcwt.network.ManualStonecutterRecipePacket;
import com.lhy.wcwt.network.ManualWorkspaceModePacket;
import com.lhy.wcwt.network.PatternModePacket;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** The crafting grid, or the anvil, smithing table or stonecutter in its place. */
final class ManualWorkspaceView extends TerminalSection {
    private static final ResourceLocation ICONS =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_states.png");
    private static final ResourceLocation BACKGROUNDS =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_extended_crafting.png");
    /** The same as for the anvil block. */
    private static final int TOO_EXPENSIVE = 40;

    /** The button of the current mode, which opens the next one. There is no room for tabs if the terminal is expanded. */
    private final Map<ManualWorkspaceMode, AbstractWidget> cycleButtons = new EnumMap<>(ManualWorkspaceMode.class);
    /** Used instead in the collapsed terminal. */
    private final Map<ManualWorkspaceMode, AbstractWidget> tabs = new EnumMap<>(ManualWorkspaceMode.class);
    private final ToggleButton itemSubstitution;
    private final ToggleButton fluidSubstitution;
    private final EditBox itemName;
    private final StonecuttingRecipeGrid recipes;
    private @Nullable AbstractWidget clearToNetwork;
    private @Nullable AbstractWidget clearToInventory;
    /** Whether the name that is set at the moment comes from the server. */
    private boolean receivingName;

    ManualWorkspaceView(WirelessComprehensiveWorkTerminalScreen screen) {
        super(screen);
        recipes = new StonecuttingRecipeGrid(screen, "manual_stonecutter_scrollbar", 18, 20);

        addMode(ManualWorkspaceMode.CRAFTING, "gui.ae2.CraftingTerminal", 32,
                "manual_tab_button0", "manual_mode_button0", ManualWorkspaceMode.SMITHING);
        addMode(ManualWorkspaceMode.ANVIL, "gui.wcwt.manual_workspace.anvil", 48,
                "manual_tab_button1", "manual_mode_button2", ManualWorkspaceMode.STONECUTTER);
        addMode(ManualWorkspaceMode.SMITHING, "gui.wcwt.manual_workspace.smithing", 64,
                "manual_tab_button2", "manual_mode_button1", ManualWorkspaceMode.ANVIL);
        addMode(ManualWorkspaceMode.STONECUTTER, "gui.wcwt.manual_workspace.stonecutter", 80,
                "manual_tab_button3", "manual_mode_button3", ManualWorkspaceMode.CRAFTING);

        itemName = new TransparentEditBox(font(), 0, 0, 88, 12, Component.empty());
        itemName.setCanLoseFocus(true);
        itemName.setTextColor(-1);
        itemName.setTextColorUneditable(-1);
        itemName.setBordered(false);
        itemName.setMaxLength(AnvilMenu.MAX_NAME_LENGTH);
        itemName.setResponder(name -> {
            if (!receivingName && menu.setManualAnvilName(name)) {
                PacketDistributor.sendToServer(new ManualAnvilNamePacket(name));
            }
        });
        screen.addStyledWidget("manual_anvil_name", itemName);

        itemSubstitution = PatternEncodingView.itemSubstitutionButton(enabled -> {
            menu.setManualCraftingItemSubstitution(enabled);
            PacketDistributor.sendToServer(
                    new PatternModePacket(PatternModePacket.MODE_MANUAL_ITEM_SUBSTITUTION, enabled));
        });
        screen.addStyledWidget("wcwtManualPatternSubstitutions", itemSubstitution);
        fluidSubstitution = PatternEncodingView.fluidSubstitutionButton(enabled -> {
            menu.setManualCraftingFluidSubstitution(enabled);
            PacketDistributor.sendToServer(
                    new PatternModePacket(PatternModePacket.MODE_MANUAL_FLUID_SUBSTITUTION, enabled));
        });
        screen.addStyledWidget("wcwtManualPatternFluidSubstitutions", fluidSubstitution);
    }

    private void addMode(ManualWorkspaceMode mode, String name, int iconU, String tabId, String cycleButtonId,
                         ManualWorkspaceMode next) {
        var tab = new ManualModeTabButton(iconU, 48, Component.translatable(name),
                () -> menu.getManualWorkspaceMode() == mode, ignored -> switchTo(mode));
        tabs.put(mode, tab);
        screen.addStyledWidget(tabId, tab);

        var cycleButton = new IconButton(0, 0, 8, 8, iconU, 48, iconU, 48, 9, 7, ICONS,
                Component.translatable(name), ignored -> switchTo(next))
                .drawIconOverToolbarBackground()
                .disableHoverPressOffset();
        cycleButtons.put(mode, cycleButton);
        screen.addStyledWidget(cycleButtonId, cycleButton);
    }

    private void switchTo(ManualWorkspaceMode mode) {
        menu.setManualWorkspaceMode(mode);
        update();
        PacketDistributor.sendToServer(new ManualWorkspaceModePacket(mode.ordinal()));
    }

    /** The buttons that change the mode. */
    Collection<AbstractWidget> modeButtons() {
        return screen.isCollapsed() ? tabs.values() : cycleButtons.values();
    }

    Collection<AbstractWidget> optionButtons() {
        return List.of(itemSubstitution, fluidSubstitution);
    }

    /** Finds the buttons that AE2 adds for its own crafting grid. */
    void init() {
        clearToNetwork = screen.styledWidget("clearCraftingGrid");
        clearToInventory = screen.styledWidget("clearToPlayerInv");
        update();
    }

    /** Has to be called once per frame. */
    void update() {
        var mode = menu.getManualWorkspaceMode();
        boolean collapsed = screen.isCollapsed();
        tabs.values().forEach(tab -> setVisible(tab, collapsed));
        cycleButtons.forEach((shown, button) -> setVisible(button, !collapsed && shown == mode));
        updateClearButtons(mode);

        boolean crafting = mode == ManualWorkspaceMode.CRAFTING;
        setVisible(itemSubstitution, crafting);
        itemSubstitution.setState(menu.isManualCraftingItemSubstitution());
        setVisible(fluidSubstitution, crafting);
        fluidSubstitution.setState(menu.isManualCraftingFluidSubstitution());
        var grid = slot("CRAFTING_GRID", 79, 214);
        place(SlotSemantics.CRAFTING_GRID, crafting, grid.left(), grid.top(), 3);
        place(SlotSemantics.CRAFTING_RESULT, crafting, slot("CRAFTING_RESULT", 149, 196));

        boolean smithing = mode == ManualWorkspaceMode.SMITHING;
        place(WcwtSlotSemantics.WCWT_MANUAL_SMITHING_TEMPLATE, smithing,
                widget("manual_smithing_template_slot", 79, 194, 18, 18));
        place(WcwtSlotSemantics.WCWT_MANUAL_SMITHING_BASE, smithing,
                widget("manual_smithing_base_slot", 97, 194, 18, 18));
        place(WcwtSlotSemantics.WCWT_MANUAL_SMITHING_ADDITION, smithing,
                widget("manual_smithing_addition_slot", 115, 194, 18, 18));
        place(WcwtSlotSemantics.WCWT_MANUAL_SMITHING_RESULT, smithing,
                widget("manual_smithing_result_slot", 149, 196, 18, 18));

        boolean anvil = mode == ManualWorkspaceMode.ANVIL;
        place(WcwtSlotSemantics.WCWT_MANUAL_ANVIL_LEFT, anvil, widget("manual_anvil_left_slot", 79, 194, 18, 18));
        place(WcwtSlotSemantics.WCWT_MANUAL_ANVIL_RIGHT, anvil, widget("manual_anvil_right_slot", 115, 194, 18, 18));
        place(WcwtSlotSemantics.WCWT_MANUAL_ANVIL_RESULT, anvil, widget("manual_anvil_result_slot", 149, 196, 18, 18));
        updateItemName(anvil);

        boolean stonecutter = mode == ManualWorkspaceMode.STONECUTTER;
        place(WcwtSlotSemantics.WCWT_MANUAL_STONECUTTER_INPUT, stonecutter,
                widget("manual_stonecutter_input_slot", 81, 174, 16, 16));
        place(WcwtSlotSemantics.WCWT_MANUAL_STONECUTTER_RESULT, stonecutter,
                widget("manual_stonecutter_result_slot", 129, 174, 16, 16));
        if (stonecutter) {
            var products = widget("manual_stonecutter_candidates", 79, 217, 72, 40);
            recipes.moveTo(products.left(), products.top());
            recipes.update(menu.getManualStonecutterRecipes(), menu.getManualStonecutterRecipeId());
        } else {
            recipes.hide();
        }
    }

    private void updateClearButtons(ManualWorkspaceMode mode) {
        var toNetwork = widget("clearCraftingGrid", 134, 214, 8, 8);
        var toInventory = widget("clearToPlayerInv", 144, 214, 8, 8);
        // The collapsed terminal has the smithing slots where the buttons would be.
        if (mode == ManualWorkspaceMode.ANVIL || mode == ManualWorkspaceMode.SMITHING && screen.isCollapsed()) {
            toNetwork = widget("manual_clearCraftingGrid_anvil", toNetwork);
            toInventory = widget("manual_clearToPlayerInv_anvil", toInventory);
        } else if (mode == ManualWorkspaceMode.STONECUTTER) {
            toNetwork = widget("manual_clearCraftingGrid_stonecutter", toNetwork);
            toInventory = widget("manual_clearToPlayerInv_stonecutter", toInventory);
        }
        move(clearToNetwork, toNetwork.left(), toNetwork.top());
        setVisible(clearToNetwork, true);
        move(clearToInventory, toInventory.left(), toInventory.top());
        setVisible(clearToInventory, true);
    }

    private void updateItemName(boolean visible) {
        setVisible(itemName, visible);
        if (!visible) {
            stopTyping();
        } else if (!itemName.isFocused() && !itemName.getValue().equals(menu.getManualAnvilName())) {
            receivingName = true;
            try {
                itemName.setValue(menu.getManualAnvilName());
            } finally {
                receivingName = false;
            }
        }
    }

    boolean isTyping() {
        return itemName.isFocused();
    }

    private void stopTyping() {
        itemName.setFocused(false);
        if (screen.getFocused() == itemName) {
            screen.setFocused(null);
        }
    }

    boolean keyPressed(int key, int scanCode, int modifiers) {
        if (!itemName.isVisible() || !itemName.isFocused()) {
            return false;
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_ESCAPE) {
            stopTyping();
        } else {
            itemName.keyPressed(key, scanCode, modifiers);
        }
        // No other shortcut may react while a name is typed.
        return true;
    }

    /** Takes the click if it was on the name or a recipe. */
    boolean clicked(double mouseX, double mouseY) {
        if (itemName.isVisible()) {
            if (itemName.isMouseOver(mouseX, mouseY)) {
                screen.setFocused(itemName);
                return itemName.mouseClicked(mouseX, mouseY, 0);
            }
            stopTyping();
        }
        var recipe = recipes.clicked(mouseX, mouseY);
        if (recipe == null) {
            return false;
        }
        PacketDistributor.sendToServer(new ManualStonecutterRecipePacket(recipe));
        menu.setManualStonecutterRecipeId(recipe);
        return true;
    }

    /** Takes the click if it was on the product. The server makes it like AE2 does in its crafting grid. */
    boolean clicked(@Nullable Slot slot, int button) {
        if (button != 0 && button != 1 || !menu.isManualWorkspaceResultSlot(slot)) {
            return false;
        }
        InventoryAction action;
        if (Screen.hasShiftDown()) {
            action = InventoryAction.CRAFT_SHIFT;
        } else if (InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), GLFW.GLFW_KEY_SPACE)) {
            action = InventoryAction.CRAFT_ALL;
        } else {
            action = button == 1 ? InventoryAction.CRAFT_STACK : InventoryAction.CRAFT_ITEM;
        }
        PacketDistributor.sendToServer(new InventoryActionPacket(action, slot.index, 0));
        return true;
    }

    boolean scrolled(double mouseX, double mouseY, double wheel) {
        return menu.getManualWorkspaceMode() == ManualWorkspaceMode.STONECUTTER
                && isOver(stonecutterArea(), mouseX, mouseY) && recipes.scrolled(mouseX, mouseY, wheel);
    }

    ItemStack productAt(double mouseX, double mouseY) {
        return recipes.productAt(mouseX, mouseY);
    }

    private Rect stonecutterArea() {
        return widget("manual_stonecutter_background", 78, 218, 88, 61);
    }

    /** Draws at the position of the terminal on the screen. */
    void renderBackground(GuiGraphics graphics, int mouseX, int mouseY) {
        switch (menu.getManualWorkspaceMode()) {
            case CRAFTING -> {
            }
            case SMITHING -> renderBackground(graphics, widget("manual_workspace_background", 78, 213, 88, 58), 0);
            case ANVIL -> renderBackground(graphics, widget("manual_workspace_background", 78, 213, 88, 58), 59);
            case STONECUTTER -> {
                renderBackground(graphics, stonecutterArea(), 118);
                recipes.render(graphics, mouseX, mouseY);
            }
        }
    }

    private void renderBackground(GuiGraphics graphics, Rect area, int v) {
        graphics.blit(BACKGROUNDS, screen.getGuiLeft() + area.left(), screen.getGuiTop() + area.top(),
                0, v, area.width(), area.height(), 256, 256);
    }

    /** Says what the anvil costs. */
    void renderLabels(GuiGraphics graphics) {
        int cost = menu.getManualAnvilCost();
        var player = Minecraft.getInstance().player;
        if (menu.getManualWorkspaceMode() != ManualWorkspaceMode.ANVIL || cost <= 0 || player == null) {
            return;
        }
        var result = menu.getSlots(WcwtSlotSemantics.WCWT_MANUAL_ANVIL_RESULT).getFirst();
        Component text;
        if (result.hasItem()) {
            text = Component.translatable("container.repair.cost", cost);
        } else if (cost >= TOO_EXPENSIVE && !player.getAbilities().instabuild) {
            text = Component.translatable("container.repair.expensive");
        } else {
            return;
        }
        boolean affordable = result.hasItem() && result.mayPickup(player);
        var position = widget("manual_anvil_cost", 79, 194, 0, 0);
        WcwtTextRendering.drawString(graphics, font(), text, position.left(), position.top(),
                affordable ? 0x80FF20 : 0xFF6060, true);
    }
}
