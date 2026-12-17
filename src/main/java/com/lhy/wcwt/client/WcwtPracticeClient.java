package com.lhy.wcwt.client;

import com.lhy.wcwt.client.gui.WcwtPracticeOverlay;
import com.lhy.wcwt.client.gui.WcwtPracticeRecipeView;
import com.lhy.wcwt.network.WcwtPracticePacket;
import com.lhy.wcwt.practice.WcwtPractice;
import com.lhy.wcwt.practice.WcwtPracticeStep;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.Nullable;

public final class WcwtPracticeClient {
    private static final WcwtPracticePacket.State INACTIVE =
            new WcwtPracticePacket.State(WcwtPracticeStep.INACTIVE, "", "");
    private static WcwtPracticePacket.State state = INACTIVE;
    static final WcwtPracticeOverlay OVERLAY = new WcwtPracticeOverlay();

    private WcwtPracticeClient() {
    }

    public static void receive(WcwtPracticePacket.State update, IPayloadContext context) {
        state = update;
    }

    static void clear() {
        state = INACTIVE;
        OVERLAY.clearScreen();
    }

    public static WcwtPracticePacket.State state() {
        return inRoom() ? state : INACTIVE;
    }

    public static boolean inRoom() {
        var level = Minecraft.getInstance().level;
        return level != null && level.dimension().equals(WcwtPractice.DIMENSION);
    }

    public static String resolveSearch(String search) {
        var current = state();
        return current.search().equals(search) && !current.target().isEmpty() ? current.target() : search;
    }

    static void renderOverlay(Screen screen, GuiGraphics graphics) {
        var step = state().step();
        if (step == WcwtPracticeStep.INACTIVE) {
            return;
        }
        if (screen instanceof WirelessComprehensiveWorkTerminalScreen terminal) {
            OVERLAY.render(screen, graphics, step.chapter(), terminal.practiceHints().of(step), terminal.getJeiGuiBounds(),
                    terminal.practiceHints().guideButton());
        } else if (WcwtPracticeRecipeView.isTransfer(step)) {
            var page = WcwtPracticeRecipeView.page(screen, step);
            if (page != null) {
                OVERLAY.render(screen, graphics, step.chapter(), recipeHint(step, page), page.bounds(), null);
            }
        }
    }

    @Nullable
    public static Rect2i overlayBounds(Screen screen) {
        return state().step() == WcwtPracticeStep.INACTIVE ? null : OVERLAY.bounds(screen);
    }

    static WcwtPracticeOverlay.Hint recipeSearchHint(WcwtPracticeStep step) {
        var item = WcwtPracticeRecipeView.ingredient(step);
        var search = WcwtPracticeRecipeView.search(item);
        var name = item.getDescription();
        if (search == null) {
            return new WcwtPracticeOverlay.Hint(Component.translatable("gui.wcwt.practice.action.recipe_shortcut", name),
                    null, () -> WcwtPracticeRecipeView.openRecipes(item));
        }
        if (!search.text().isBlank() && search.results() != null) {
            return new WcwtPracticeOverlay.Hint("action.open_recipe", search.results(), name);
        }
        return new WcwtPracticeOverlay.Hint("action.search_recipe", search.field(), name);
    }

    private static WcwtPracticeOverlay.Hint recipeHint(WcwtPracticeStep step, WcwtPracticeRecipeView.Page page) {
        if (!page.smelting()) {
            return new WcwtPracticeOverlay.Hint("action.smelting", page.smeltingTab());
        }
        if (page.transfer() != null) {
            return new WcwtPracticeOverlay.Hint("action.transfer", page.transfer());
        }
        var rawOre = step == WcwtPracticeStep.TRANSFER_IRON
                ? net.minecraft.world.item.Items.RAW_IRON : net.minecraft.world.item.Items.RAW_GOLD;
        return new WcwtPracticeOverlay.Hint("action.find_recipe", page.nextPage(), rawOre.getDescription());
    }

    static void renderHud(GuiGraphics graphics, DeltaTracker deltaTracker) {
        var minecraft = Minecraft.getInstance();
        if (minecraft.screen != null || state().step() == WcwtPracticeStep.INACTIVE) {
            return;
        }
        var lines = minecraft.font.split(Component.translatable("gui.wcwt.practice.reopen"), 220);
        int y = 8;
        for (var line : lines) {
            graphics.drawString(minecraft.font, line, 8, y, 0xFFFFD483, true);
            y += 10;
        }
    }
}
