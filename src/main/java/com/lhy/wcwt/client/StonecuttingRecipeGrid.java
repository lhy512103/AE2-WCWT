package com.lhy.wcwt.client;

import appeng.client.Point;
import appeng.client.gui.widgets.Scrollbar;
import com.lhy.wcwt.client.gui.panels.ExtendedPanelLayout.Rect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;

/** The products of a stonecutter, of which the player picks one. Shows two rows and scrolls through the rest. */
final class StonecuttingRecipeGrid extends TerminalSection {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/pattern_modes.png");
    private static final int COLUMNS = 4;
    private static final int ROWS = 2;
    private static final int BUTTON_WIDTH = 20;
    private static final int BUTTON_HEIGHT = 22;

    private final Scrollbar scrollbar;
    private final int cellWidth;
    private final int cellHeight;
    private List<RecipeHolder<StonecutterRecipe>> recipes = List.of();
    private @Nullable ResourceLocation selected;
    private int left;
    private int top;

    StonecuttingRecipeGrid(WirelessComprehensiveWorkTerminalScreen screen, String scrollbarId,
                           int cellWidth, int cellHeight) {
        super(screen);
        scrollbar = screen.addScrollbar(scrollbarId);
        this.cellWidth = cellWidth;
        this.cellHeight = cellHeight;
    }

    /** Has to be called once per frame. Shows nothing if there are no recipes. */
    void update(List<RecipeHolder<StonecutterRecipe>> recipes, @Nullable ResourceLocation selected) {
        this.recipes = recipes;
        int hiddenRows = Math.max(0, Math.ceilDiv(recipes.size(), COLUMNS) - ROWS);
        scrollbar.setRange(0, hiddenRows, ROWS);
        scrollbar.setVisible(hiddenRows > 0);
        if (!Objects.equals(this.selected, selected)) {
            this.selected = selected;
            scrollToSelected();
        }
    }

    void hide() {
        update(List.of(), null);
    }

    void moveTo(int left, int top) {
        this.left = left;
        this.top = top;
    }

    void moveScrollbarTo(int x, int y) {
        scrollbar.setPosition(new Point(x, y));
    }

    private void scrollToSelected() {
        for (int i = 0; i < recipes.size(); i++) {
            if (recipes.get(i).id().equals(selected)) {
                int row = i / COLUMNS;
                // As far as needed and no further.
                scrollbar.setCurrentScroll(Math.clamp(scrollbar.getCurrentScroll(), Math.max(0, row - ROWS + 1), row));
                return;
            }
        }
    }

    private int firstShown() {
        return scrollbar.getCurrentScroll() * COLUMNS;
    }

    private int shown() {
        return Math.clamp(recipes.size() - firstShown(), 0, COLUMNS * ROWS);
    }

    private Rect cell(int index) {
        return new Rect(left + index % COLUMNS * cellWidth, top + index / COLUMNS * cellHeight, cellWidth, cellHeight);
    }

    private @Nullable RecipeHolder<StonecutterRecipe> recipeAt(double mouseX, double mouseY) {
        for (int i = 0; i < shown(); i++) {
            if (isOver(cell(i), mouseX, mouseY)) {
                return recipes.get(firstShown() + i);
            }
        }
        return null;
    }

    /** The recipe that was clicked, null if none was. */
    @Nullable
    ResourceLocation clicked(double mouseX, double mouseY) {
        var recipe = recipeAt(mouseX, mouseY);
        if (recipe == null) {
            return null;
        }
        Minecraft.getInstance().getSoundManager()
                .play(SimpleSoundInstance.forUI(SoundEvents.UI_STONECUTTER_SELECT_RECIPE, 1.0F));
        return recipe.id();
    }

    boolean scrolled(double mouseX, double mouseY, double wheel) {
        return scroll(scrollbar, mouseX, mouseY, wheel);
    }

    boolean renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        var recipe = recipeAt(mouseX, mouseY);
        if (recipe != null) {
            graphics.renderTooltip(font(), productOf(recipe), mouseX, mouseY);
        }
        return recipe != null;
    }

    private ItemStack productOf(RecipeHolder<StonecutterRecipe> recipe) {
        return recipe.value().getResultItem(menu.getPlayer().registryAccess());
    }

    /** Draws at the position of the terminal on the screen. */
    void render(GuiGraphics graphics, int mouseX, int mouseY) {
        for (int i = 0; i < shown(); i++) {
            var recipe = recipes.get(firstShown() + i);
            var cell = cell(i);
            boolean isSelected = recipe.id().equals(selected);
            boolean isHovered = isOver(cell, mouseX, mouseY);
            int x = screen.getGuiLeft() + cell.left();
            int y = screen.getGuiTop() + cell.top();
            int v = 140 + (isSelected ? BUTTON_HEIGHT : isHovered ? 2 * BUTTON_HEIGHT : 0);
            graphics.blit(TEXTURE, x, y, cellWidth, cellHeight, 124, v, BUTTON_WIDTH, BUTTON_HEIGHT, 256, 256);

            var product = productOf(recipe);
            int itemX = x + (cellWidth - 16) / 2;
            int itemY = y + (isSelected || isHovered ? 3 : 2);
            graphics.renderItem(product, itemX, itemY);
            graphics.renderItemDecorations(font(), product, itemX, itemY);
        }
    }
}
