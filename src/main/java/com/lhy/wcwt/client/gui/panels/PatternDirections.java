package com.lhy.wcwt.client.gui.panels;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.AEKey;
import appeng.client.gui.Icon;
import appeng.crafting.pattern.AEProcessingPattern;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.client.gui.WcwtSlotBatch;
import com.lhy.wcwt.client.gui.WcwtTextureBatch;
import com.lhy.wcwt.compat.AdvancedAePatternCompat;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.lhy.wcwt.network.DirectionChangePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The ingredients of the selected pattern, and the side of the machine that each of them goes to. */
final class PatternDirections {
    private static final int VISIBLE_ROWS = 3;
    private static final int ROW_SPACING = 20;
    private static final int LIST_LEFT = 16;
    private static final int LIST_TOP = 19;
    private static final int SCROLLBAR_LEFT = 6;
    private static final int SCROLLBAR_TOP = 20;
    private static final int SCROLLBAR_HEIGHT = 56;
    private static final int BUTTONS_LEFT = LIST_LEFT + 21;
    private static final int BUTTON_SPACING = 13;
    private static final int BUTTON_WIDTH = 12;
    private static final int BUTTON_HEIGHT = 14;

    private enum Side {
        ANY(null), NORTH(Direction.NORTH), EAST(Direction.EAST), SOUTH(Direction.SOUTH), WEST(Direction.WEST),
        UP(Direction.UP), DOWN(Direction.DOWN);

        private final @Nullable Direction direction;
        private final ResourceLocation texture;
        private final ResourceLocation selectedTexture;
        private final List<Component> tooltip;

        Side(@Nullable Direction direction) {
            this.direction = direction;
            var name = direction == null ? "any" : direction.getName();
            texture = WcwtMod.id("textures/guis/" + name + "_button.png");
            selectedTexture = WcwtMod.id("textures/guis/" + name + "_button_selected.png");
            tooltip = List.of(Component.translatable("gui.wcwt.direction." + name));
        }
    }

    private static final Side[] SIDES = Side.values();

    private record Ingredient(AEKey key, ItemStack icon) {
    }

    private record Button(Ingredient ingredient, Side side, Rect2i area) {
    }

    private final ExtendedUIPanel panel;
    private final WirelessComprehensiveWorkTerminalMenu menu;
    private final PanelScrollbar scrollbar = new PanelScrollbar(SCROLLBAR_HEIGHT);

    private ItemStack pattern = ItemStack.EMPTY;
    private Map<AEKey, @Nullable Direction> directions = Map.of();
    private List<Ingredient> ingredients = List.of();

    PatternDirections(ExtendedUIPanel panel, WirelessComprehensiveWorkTerminalMenu menu) {
        this.panel = panel;
        this.menu = menu;
    }

    void moved() {
        scrollbar.place(panel.getX() + SCROLLBAR_LEFT, panel.getY() + SCROLLBAR_TOP);
    }

    // What is in the pattern

    private void update() {
        var slot = menu.getSelectedPatternSlot();
        var selected = slot == null ? ItemStack.EMPTY : slot.getItem();
        if (ItemStack.matches(selected, pattern)) {
            return;
        }
        pattern = selected.copy();
        directions = read(selected);
        ingredients = directions.keySet().stream()
                .map(key -> new Ingredient(key, key.wrapForDisplayOrFilter())).toList();
        scrollbar.setRange(0, Math.max(0, ingredients.size() - VISIBLE_ROWS), 1);
    }

    private static Map<AEKey, @Nullable Direction> read(ItemStack pattern) {
        var result = new LinkedHashMap<AEKey, @Nullable Direction>();
        var level = Minecraft.getInstance().level;
        if (pattern.isEmpty() || level == null) {
            return result;
        }
        var advanced = AdvancedAePatternCompat.view(pattern, level, false);
        if (advanced != null) {
            for (var input : advanced.inputs()) {
                if (input != null) {
                    result.putIfAbsent(input.what(), advanced.dirMap().get(input.what()));
                }
            }
            return result;
        }
        var details = PatternDetailsHelper.decodePattern(pattern, level);
        if (details instanceof AEProcessingPattern processing) {
            for (var input : processing.getSparseInputs()) {
                if (input != null) {
                    result.putIfAbsent(input.what(), null);
                }
            }
        } else if (details != null) {
            for (var input : details.getInputs()) {
                var possible = input.getPossibleInputs();
                if (possible.length > 0 && possible[0] != null) {
                    result.putIfAbsent(possible[0].what(), null);
                }
            }
        }
        return result;
    }

    private @Nullable Ingredient ingredientIn(int row) {
        int index = scrollbar.getCurrentScroll() + row;
        return index < ingredients.size() ? ingredients.get(index) : null;
    }

    // Drawing

    void render(GuiGraphics graphics, int mouseX, int mouseY) {
        update();
        int left = panel.getX() + LIST_LEFT;
        int top = panel.getY() + LIST_TOP;
        try (var slots = new WcwtTextureBatch(graphics, Icon.TEXTURE)) {
            for (int row = 0; row < VISIBLE_ROWS && ingredientIn(row) != null; row++) {
                slots.add(Icon.SLOT_BACKGROUND, left, top + row * ROW_SPACING);
            }
        }
        var items = WcwtSlotBatch.get();
        items.collect(graphics, () -> {
            for (int row = 0; row < VISIBLE_ROWS; row++) {
                var ingredient = ingredientIn(row);
                if (ingredient != null) {
                    items.renderItem(ingredient.icon, left + 1, top + 1 + row * ROW_SPACING);
                }
            }
        });
        items.draw();
        for (var side : SIDES) {
            renderButtons(graphics, side, false);
            renderButtons(graphics, side, true);
        }
        scrollbar.render(graphics, mouseX, mouseY);

        var hovered = buttonAt(mouseX, mouseY);
        if (hovered != null) {
            panel.setTooltip(hovered.side.tooltip, hovered.area);
        }
    }

    private void renderButtons(GuiGraphics graphics, Side side, boolean selected) {
        try (var buttons = new WcwtTextureBatch(graphics, selected ? side.selectedTexture : side.texture, 16)) {
            for (int row = 0; row < VISIBLE_ROWS; row++) {
                var ingredient = ingredientIn(row);
                if (ingredient != null && (directions.get(ingredient.key) == side.direction) == selected) {
                    var area = buttonArea(row, side.ordinal());
                    buttons.add(area.getX(), area.getY(), BUTTON_WIDTH, BUTTON_HEIGHT, 0, 0, 1.0F);
                }
            }
        }
    }

    private Rect2i buttonArea(int row, int column) {
        return panel.area(BUTTONS_LEFT + column * BUTTON_SPACING, LIST_TOP + 1 + row * ROW_SPACING, BUTTON_WIDTH,
                BUTTON_HEIGHT);
    }

    // Input

    private @Nullable Button buttonAt(double mouseX, double mouseY) {
        int column = Math.floorDiv((int) mouseX - panel.getX() - BUTTONS_LEFT, BUTTON_SPACING);
        int row = Math.floorDiv((int) mouseY - panel.getY() - LIST_TOP - 1, ROW_SPACING);
        if (column < 0 || column >= SIDES.length || row < 0 || row >= VISIBLE_ROWS) {
            return null;
        }
        var ingredient = ingredientIn(row);
        var area = buttonArea(row, column);
        return ingredient != null && area.contains((int) mouseX, (int) mouseY)
                ? new Button(ingredient, SIDES[column], area) : null;
    }

    boolean clicked(double mouseX, double mouseY, int button) {
        if (scrollbar.clicked(mouseX, mouseY, button)) {
            return true;
        }
        var clicked = button == 0 ? buttonAt(mouseX, mouseY) : null;
        if (clicked == null) {
            return false;
        }
        // Shown before the server answers.
        directions.put(clicked.ingredient.key, clicked.side.direction);
        PacketDistributor.sendToServer(new DirectionChangePacket(clicked.ingredient.key, clicked.side.direction));
        ExtendedUIPanel.playClick();
        return true;
    }

    void released(double mouseX, double mouseY, int button) {
        scrollbar.released(mouseX, mouseY, button);
    }

    boolean dragged(double mouseX, double mouseY, int button) {
        return scrollbar.dragged(mouseX, mouseY, button);
    }

    boolean scrolled(double mouseX, double mouseY, double wheel) {
        if (!panel.area(0, SCROLLBAR_TOP - 2, panel.getWidth(), SCROLLBAR_HEIGHT + 4)
                .contains((int) mouseX, (int) mouseY)) {
            return false;
        }
        scrollbar.scrolled(mouseX, mouseY, wheel);
        return true;
    }
}
