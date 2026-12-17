package com.lhy.wcwt.compat.jei;

import appeng.client.gui.Icon;
import com.lhy.wcwt.config.WcwtClientConfig;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.buttons.IButtonState;
import mezz.jei.api.gui.buttons.IIconButtonController;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.inputs.IJeiUserInput;
import mezz.jei.api.recipe.advanced.IRecipeButtonControllerFactory;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import org.jetbrains.annotations.Nullable;

/**
 * JEI 配方页额外的锤子按钮：从 ME 网络 / 背包把材料拉进手动工作区。
 * 取代原先的「合成网格锁定」开关，「+」按钮始终写入样板编码区。
 * 使用 JEI 15.38+ 的官方 {@link IRecipeButtonControllerFactory} API。
 */
public final class WcwtJeiPullItemsButton implements IRecipeButtonControllerFactory {
    static @Nullable IRecipeTransferHandlerHelper helper;

    @Override
    public <T> IIconButtonController createButtonController(IRecipeLayoutDrawable<T> recipeLayout) {
        return new Controller(recipeLayout);
    }

    private static @Nullable WirelessComprehensiveWorkTerminalMenu currentMenu() {
        var player = Minecraft.getInstance().player;
        if (player == null || !WcwtClientConfig.enableRecipePullTransfer()) {
            return null;
        }
        return player.containerMenu instanceof WirelessComprehensiveWorkTerminalMenu menu ? menu : null;
    }

    private static final class Controller implements IIconButtonController {
        private final IRecipeLayoutDrawable<?> recipeLayout;
        private @Nullable IRecipeTransferError preview;

        private final IDrawable icon = new IDrawable() {
            @Override
            public int getWidth() {
                return 10;
            }

            @Override
            public int getHeight() {
                return 10;
            }

            @Override
            public void draw(GuiGraphics graphics, int xOffset, int yOffset) {
                var hammer = Icon.CRAFT_HAMMER.getBlitter().dest(xOffset, yOffset, 10, 10);
                if (!WcwtPullRecipeTransfer.canActivate(preview)) {
                    hammer.color(0.45F, 0.45F, 0.45F);
                }
                hammer.blit(graphics);
            }
        };

        private Controller(IRecipeLayoutDrawable<?> recipeLayout) {
            this.recipeLayout = recipeLayout;
        }

        @Override
        public void initState(IButtonState state) {
            state.setIcon(icon);
            // JEI also initializes layouts that never become visible. Only scan the ME on update.
            preview = null;
            state.setVisible(currentMenu() != null && helper != null
                    && WcwtPullRecipeTransfer.hasPullableInputs(recipeLayout.getRecipeSlotsView()));
            state.setActive(false);
        }

        @Override
        public void updateState(IButtonState state) {
            preview = createPreview();
            boolean show = preview != null;
            state.setVisible(show);
            state.setActive(show && WcwtPullRecipeTransfer.canActivate(preview));
        }

        @Override
        public void drawExtras(GuiGraphics graphics, Rect2i buttonArea, int mouseX, int mouseY, float partialTicks) {
            if (preview == null
                    || mouseX < buttonArea.getX() || mouseX >= buttonArea.getX() + buttonArea.getWidth()
                    || mouseY < buttonArea.getY() || mouseY >= buttonArea.getY() + buttonArea.getHeight()) {
                return;
            }
            var rect = recipeLayout.getRect();
            preview.showError(graphics, mouseX, mouseY, recipeLayout.getRecipeSlotsView(), rect.getX(), rect.getY());
        }

        @Override
        public boolean onPress(IJeiUserInput input) {
            var menu = currentMenu();
            var player = Minecraft.getInstance().player;
            if (menu == null || player == null || helper == null || !WcwtPullRecipeTransfer.canActivate(preview)) {
                return false;
            }
            if (input.isSimulate()) {
                return true;
            }
            WcwtRecipeTransferHandler.pullToManualWorkspace(menu, recipeLayout.getRecipe(),
                    recipeLayout.getRecipeSlotsView(), player, true, helper);
            Screen screen = Minecraft.getInstance().screen;
            if (screen != null) {
                screen.onClose();
            }
            return true;
        }

        @Override
        public void getTooltips(ITooltipBuilder tooltip) {
            if (preview != null) {
                preview.getTooltip(tooltip);
            }
        }

        private @Nullable IRecipeTransferError createPreview() {
            var menu = currentMenu();
            var player = Minecraft.getInstance().player;
            if (menu == null || player == null || helper == null
                    || !WcwtPullRecipeTransfer.hasPullableInputs(recipeLayout.getRecipeSlotsView())) {
                return null;
            }
            return WcwtRecipeTransferHandler.pullToManualWorkspace(menu, recipeLayout.getRecipe(),
                    recipeLayout.getRecipeSlotsView(), player, false, helper);
        }
    }
}
