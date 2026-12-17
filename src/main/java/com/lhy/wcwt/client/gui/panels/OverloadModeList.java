package com.lhy.wcwt.client.gui.panels;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import com.lhy.wcwt.client.gui.panels.ExtendedPanelLayout.Rect;
import com.lhy.wcwt.compat.LightningTechOverloadCompat;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.lhy.wcwt.network.ResonatingLightningPatternActionPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The items of the selected pattern. For each, AE2 Lightning Tech can be told to ignore the components. Switching one
 * turns the pattern into an overload pattern.
 */
final class OverloadModeList {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2lt", "textures/gui/ae2lt_pattern_encoder.png");
    private static final ResourceLocation CHECKBOX_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/checkbox.png");
    private static final int VISIBLE_ROWS = 3;
    private static final int ROW_SPACING = 22;
    private static final int ROW_PADDING = 3;
    private static final int SLOT_LEFT = 19;
    private static final int SLOT_SIZE = 18;
    private static final int TEXT_LEFT = 44;
    private static final int SWITCH_LEFT = 102;
    private static final int SWITCH_WIDTH = 22;
    private static final int SWITCH_HEIGHT = 12;
    private static final int SLIDER_WIDTH = 7;
    private static final int SLIDER_HEIGHT = 15;

    private static final class Entry {
        private final boolean input;
        private final int slot;
        private final ItemStack stack;
        private boolean idOnly;

        private Entry(boolean input, int slot, ItemStack stack, boolean idOnly) {
            this.input = input;
            this.slot = slot;
            this.stack = stack;
            this.idOnly = idOnly;
        }
    }

    private final ExtendedUIPanel panel;
    private final WirelessComprehensiveWorkTerminalMenu menu;
    private final Rect list;
    private final Rect scrollbar;
    private @Nullable Slot patternSlot;
    private ItemStack pattern = ItemStack.EMPTY;
    private List<Entry> entries = List.of();
    private int scroll;
    private boolean scrolling;

    OverloadModeList(ExtendedUIPanel panel, WirelessComprehensiveWorkTerminalMenu menu, ExtendedPanelLayout layout) {
        this.panel = panel;
        this.menu = menu;
        list = layout.widget("lightning_area", new Rect(13, 16, 116, 73));
        scrollbar = layout.widget("rlpc_scrollbar", new Rect(5, 19, 0, 67));
    }

    // What is in the pattern

    private void update() {
        var selected = menu.getSelectedPatternSlot();
        var stack = selected == null ? ItemStack.EMPTY : selected.getItem();
        if (selected == patternSlot && ItemStack.isSameItemSameComponents(stack, pattern)) {
            return;
        }
        patternSlot = selected;
        pattern = stack.copy();
        entries = read(stack);
        scroll = Math.min(scroll, hiddenRows());
    }

    private static List<Entry> read(ItemStack pattern) {
        var level = Minecraft.getInstance().level;
        var details = pattern.isEmpty() || level == null ? null : PatternDetailsHelper.decodePattern(pattern, level);
        if (details == null) {
            return List.of();
        }
        boolean isOverload = LightningTechOverloadCompat.isOverloadPattern(pattern);
        var idOnlyInputs = isOverload ? LightningTechOverloadCompat.inputIdOnlySlots(pattern) : Set.<Integer>of();
        var idOnlyOutputs = isOverload ? LightningTechOverloadCompat.outputIdOnlySlots(pattern) : Set.<Integer>of();
        var result = new ArrayList<Entry>();
        var inputs = details.getInputs();
        for (int slot = 0; slot < inputs.length; slot++) {
            for (var possible : inputs[slot].getPossibleInputs()) {
                var stack = toItem(possible);
                if (!stack.isEmpty()) {
                    result.add(new Entry(true, slot, stack, idOnlyInputs.contains(slot)));
                    break;
                }
            }
        }
        var outputs = details.getOutputs();
        for (int slot = 0; slot < outputs.size(); slot++) {
            var stack = toItem(outputs.get(slot));
            if (!stack.isEmpty()) {
                result.add(new Entry(false, slot, stack, idOnlyOutputs.contains(slot)));
            }
        }
        return result;
    }

    private static ItemStack toItem(GenericStack stack) {
        return stack.what() instanceof AEItemKey item ? item.toStack((int) stack.amount()) : ItemStack.EMPTY;
    }

    private void toggle(Entry entry) {
        entry.idOnly = !entry.idOnly;
        PacketDistributor.sendToServer(new ResonatingLightningPatternActionPacket(
                ResonatingLightningPatternActionPacket.Action.CONVERT_TO_OVERLOAD, idOnlySlots(true),
                idOnlySlots(false)));
    }

    private int[] idOnlySlots(boolean input) {
        return entries.stream().filter(entry -> entry.idOnly && entry.input == input).mapToInt(entry -> entry.slot)
                .toArray();
    }

    private int hiddenRows() {
        return Math.max(0, entries.size() - VISIBLE_ROWS);
    }

    private Rect2i slotArea(int row) {
        return panel.area(SLOT_LEFT, rowTop(row), SLOT_SIZE, SLOT_SIZE);
    }

    private Rect2i switchArea(int row) {
        return panel.area(SWITCH_LEFT, rowTop(row) + 3, SWITCH_WIDTH, SWITCH_HEIGHT);
    }

    private int rowTop(int row) {
        return list.top() + row * ROW_SPACING + ROW_PADDING;
    }

    // Drawing

    void render(GuiGraphics graphics, int mouseX, int mouseY) {
        update();
        var font = Minecraft.getInstance().font;
        for (int row = 0; row < Math.min(VISIBLE_ROWS, entries.size()); row++) {
            var entry = entries.get(scroll + row);
            var slot = slotArea(row);
            graphics.blit(TEXTURE, slot.getX(), slot.getY(), 177, 0, SLOT_SIZE, SLOT_SIZE, 256, 256);
            graphics.renderItem(entry.stack, slot.getX() + 1, slot.getY() + 1);
            graphics.renderItemDecorations(font, entry.stack, slot.getX() + 1, slot.getY() + 1);
            panel.renderText(graphics, Component.translatable(
                    entry.input ? "gui.wcwt.rlpc.entry.input" : "gui.wcwt.rlpc.entry.output"), TEXT_LEFT, rowTop(row) + 5);
            var toggle = switchArea(row);
            graphics.blit(CHECKBOX_TEXTURE, toggle.getX(), toggle.getY(), 0, entry.idOnly ? 40 : 28, SWITCH_WIDTH,
                    SWITCH_HEIGHT, 64, 64);
            if (slot.contains(mouseX, mouseY)) {
                panel.setTooltip(ExtendedUIPanel.describe(entry.stack), slot);
            } else if (toggle.contains(mouseX, mouseY)) {
                panel.setTooltip(List.of(Component.translatable(entry.idOnly
                        ? "ae2lt.gui.overload_pattern_encoder.mode.id_only"
                        : "ae2lt.gui.overload_pattern_encoder.mode.strict")), toggle);
            }
        }
        int travel = scrollbar.height() - SLIDER_HEIGHT + 1;
        int sliderTop = hiddenRows() == 0 ? 0 : Math.round(scroll / (float) hiddenRows() * travel);
        graphics.blit(TEXTURE, panel.getX() + scrollbar.left(), panel.getY() + scrollbar.top() - 1 + sliderTop, 177, 29,
                SLIDER_WIDTH, SLIDER_HEIGHT, 256, 256);
    }

    // Input

    boolean clicked(double mouseX, double mouseY) {
        if (panel.area(scrollbar.left(), scrollbar.top() - 1, SLIDER_WIDTH, scrollbar.height())
                .contains((int) mouseX, (int) mouseY)) {
            scrolling = true;
            dragged(mouseY);
            return true;
        }
        for (int row = 0; row < Math.min(VISIBLE_ROWS, entries.size()); row++) {
            if (switchArea(row).contains((int) mouseX, (int) mouseY)) {
                toggle(entries.get(scroll + row));
                return true;
            }
        }
        return false;
    }

    void released() {
        scrolling = false;
    }

    boolean dragged(double mouseY) {
        if (scrolling) {
            double position = mouseY - panel.getY() - scrollbar.top() + 1 - SLIDER_HEIGHT / 2.0;
            double progress = position / Math.max(1, scrollbar.height() - SLIDER_HEIGHT + 1);
            scroll = (int) Math.round(Math.clamp(progress, 0.0, 1.0) * hiddenRows());
        }
        return scrolling;
    }

    void scrolled(double wheel) {
        scroll = Math.clamp(scroll - (int) Math.signum(wheel), 0, hiddenRows());
    }
}
