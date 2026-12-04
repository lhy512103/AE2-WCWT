package com.lhy.wcwt.compat.emi;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import com.lhy.wcwt.client.WirelessComprehensiveWorkTerminalScreen;
import com.lhy.wcwt.client.WcwtPracticeClient;
import com.lhy.wcwt.compat.WcwtOptionalFeatureGates;
import com.lhy.wcwt.compat.WcwtPullItemsSupport;
import com.lhy.wcwt.init.ModMenus;
import dev.emi.emi.api.EmiDragDropHandler;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.Widget;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.function.Consumer;

@EmiEntrypoint
public class WcwtEmiPlugin implements EmiPlugin {
    private static final int BUTTON = 12;
    private static final int BUTTON_PITCH = 14;

    @Override
    public void register(EmiRegistry registry) {
        var hiddenItems = new HashSet<Item>(WcwtOptionalFeatureGates.hiddenUpgradeCardItems());
        if (!hiddenItems.isEmpty()) {
            registry.removeEmiStacks(stack -> hiddenItems.contains(stack.getItemStack().getItem()));
            registry.removeRecipes(recipe -> recipe.getOutputs().stream()
                    .anyMatch(output -> hiddenItems.contains(output.getItemStack().getItem())));
        }
        registry.addRecipeHandler(ModMenus.WCWT_MENU_TYPE, new WcwtEmiRecipeHandler());
        registry.addExclusionArea(WirelessComprehensiveWorkTerminalScreen.class, (screen, consumer) -> {
            consumer.accept(new Bounds(screen.getGuiLeft(), screen.getGuiTop(), screen.getXSize(), screen.getYSize()));
            var hint = WcwtPracticeClient.overlayBounds(screen);
            if (hint != null) {
                consumer.accept(new Bounds(hint.getX(), hint.getY(), hint.getWidth(), hint.getHeight()));
            }
        });
        registry.addDragDropHandler(WirelessComprehensiveWorkTerminalScreen.class, new CellConfigDragDropHandler());
    }

    private record DropTarget(Rect2i area, Consumer<AEKey> acceptor) {
    }

    private static final class CellConfigDragDropHandler
            implements EmiDragDropHandler<WirelessComprehensiveWorkTerminalScreen> {
        private static final int DROP_HIGHLIGHT_COLOR = 0x8822BB33;

        @Override
        public boolean dropStack(WirelessComprehensiveWorkTerminalScreen screen, EmiIngredient stack, int x, int y) {
            AEKey key = toAEKey(stack);
            if (key == null) {
                return false;
            }
            for (var target : collectTargets(screen)) {
                var a = target.area();
                if (x >= a.getX() && x < a.getX() + a.getWidth() && y >= a.getY() && y < a.getY() + a.getHeight()) {
                    target.acceptor().accept(key);
                    return true;
                }
            }
            return false;
        }

        @Override
        public void render(WirelessComprehensiveWorkTerminalScreen screen, EmiIngredient dragged, GuiGraphics draw,
                           int mouseX, int mouseY, float delta) {
            if (toAEKey(dragged) == null) {
                return;
            }
            for (var target : collectTargets(screen)) {
                var a = target.area();
                draw.fill(a.getX(), a.getY(), a.getX() + a.getWidth(), a.getY() + a.getHeight(), DROP_HIGHLIGHT_COLOR);
            }
        }

        private static List<DropTarget> collectTargets(WirelessComprehensiveWorkTerminalScreen screen) {
            var targets = new ArrayList<DropTarget>();
            var adv = screen.getAdvancedCodingPanel();
            if (adv != null && adv.isVisible()) {
                targets.add(new DropTarget(adv.getReplaceInputArea(), adv::setReplaceInputFromKey));
                targets.add(new DropTarget(adv.getReplaceOutputArea(), adv::setReplaceOutputFromKey));
                int total = adv.getCellConfigRows() * adv.getCellConfigCols();
                int first = adv.getCellConfigScroll() * adv.getCellConfigCols();
                for (int i = 0; i < total; i++) {
                    int idx = first + i;
                    targets.add(new DropTarget(adv.getCellConfigSlotArea(idx),
                            k -> adv.setCellConfigSlotFromKey(idx, k)));
                }
            }
            var drivePanel = screen.getDrivePanel();
            if (drivePanel != null && drivePanel.isDrawerInteractive()) {
                for (var drop : drivePanel.getConfigDropTargets()) {
                    int idx = drop.slotIndex();
                    targets.add(new DropTarget(drop.area(), k -> drivePanel.setConfigSlotFromKey(idx, k)));
                }
            }
            return targets;
        }

        @Nullable
        private static AEKey toAEKey(EmiIngredient ingredient) {
            if (ingredient == null || ingredient.isEmpty()) {
                return null;
            }
            for (var emiStack : ingredient.getEmiStacks()) {
                var itemStack = emiStack.getItemStack();
                if (!itemStack.isEmpty()) {
                    return AEItemKey.of(itemStack);
                }
                Object key = emiStack.getKey();
                if (key instanceof Fluid fluid) {
                    var fluidStack = new FluidStack(fluid, 1);
                    if (!fluidStack.isEmpty()) {
                        return AEFluidKey.of(fluidStack);
                    }
                }
            }
            return null;
        }
    }

    public static void addPullItemsButton(EmiRecipe recipe, List<Widget> widgets) {
        if (recipe == null || !WcwtPullItemsSupport.shouldShowExtraButton()) {
            return;
        }
        var handler = new WcwtEmiRecipeHandler();
        if (!handler.supportsRecipe(recipe)) {
            return;
        }
        int[] pos = pullButtonPos(recipe);
        widgets.add(new WcwtEmiPullItemsWidget(pos[0], pos[1], recipe, widgets));
    }

    private static int[] pullButtonPos(EmiRecipe recipe) {
        int height = recipe.getDisplayHeight();
        int rows = Math.max(1, (height + 10) / BUTTON_PITCH);
        int rightButtons = 1;
        if (recipe.supportsRecipeTree()) {
            rightButtons += 2;
        }
        int space = Math.min(8, height + 8 - (Math.min(rows, rightButtons) * BUTTON_PITCH - 2));
        int bottom = height + 4 - BUTTON - space / 2;
        int x = recipe.getDisplayWidth() + 5;
        int remaining = rightButtons;
        while (remaining > 0) {
            int used = Math.min(rows, remaining);
            int first = remaining - used;
            if (first == 0) {
                int fillX = x;
                int fillY = bottom;
                if (used == 1) {
                    return new int[] {fillX, fillY - BUTTON_PITCH};
                }
                return new int[] {fillX + BUTTON_PITCH, fillY};
            }
            remaining -= used;
            x += BUTTON_PITCH;
        }
        return new int[] {recipe.getDisplayWidth() + 5, Math.max(0, height - BUTTON)};
    }

}
