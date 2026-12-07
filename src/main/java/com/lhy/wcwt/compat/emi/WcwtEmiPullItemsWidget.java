package com.lhy.wcwt.compat.emi;

import appeng.client.gui.Icon;
import com.lhy.wcwt.client.WirelessComprehensiveWorkTerminalScreen;
import com.lhy.wcwt.config.WcwtClientConfig;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.handler.EmiRecipeHandler;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.Widget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** EMI 配方页右侧的锤子按钮：把材料从 ME 网络 / 背包拉进手动工作区。 */
public final class WcwtEmiPullItemsWidget extends Widget {
    private static final int SIZE = 12;
    private static final int PITCH = 14;
    private static final ResourceLocation EMI_BUTTONS =
            com.lhy.wcwt.util.ResourceLocationCompat.id("emi", "textures/gui/buttons.png");

    private final Bounds bounds;
    private final EmiRecipe recipe;

    private WcwtEmiPullItemsWidget(int x, int y, EmiRecipe recipe) {
        this.bounds = new Bounds(x, y, SIZE, SIZE);
        this.recipe = recipe;
    }

    /** 放在 EMI 右侧按钮列（填充 / 配方树 / 默认配方）的下一格。 */
    public static @Nullable WcwtEmiPullItemsWidget create(EmiRecipe recipe) {
        if (currentMenu() == null || !new WcwtEmiRecipeHandler().supportsRecipe(recipe)) {
            return null;
        }
        int height = recipe.getDisplayHeight();
        int rows = Math.max(1, (height + 10) / PITCH);
        int existing = 1 + (recipe.supportsRecipeTree() ? 2 : 0);
        int index = existing;
        int column = index / rows;
        int row = index % rows;
        int x = recipe.getDisplayWidth() + 5 + column * PITCH;
        int y = row * PITCH;
        return new WcwtEmiPullItemsWidget(x, y, recipe);
    }

    private static @Nullable WirelessComprehensiveWorkTerminalMenu currentMenu() {
        var player = Minecraft.getInstance().player;
        if (player == null || !WcwtClientConfig.enableRecipePullTransfer()) {
            return null;
        }
        return player.containerMenu instanceof WirelessComprehensiveWorkTerminalMenu menu ? menu : null;
    }

    @Override
    public Bounds getBounds() {
        return bounds;
    }

    private @Nullable WcwtEmiRecipeHandler.PreviewResult preview() {
        var menu = currentMenu();
        return menu == null ? null : WcwtEmiRecipeHandler.buildLockedGridPreview(menu, recipe);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        var preview = preview();
        if (preview == null) {
            return;
        }
        boolean canPull = preview.inputCount() > 0 && preview.anyResolved();
        boolean hovered = canPull && bounds.contains(mouseX, mouseY);
        int v = canPull ? (hovered ? 12 : 0) : 24;
        graphics.blit(EMI_BUTTONS, bounds.x(), bounds.y(), SIZE, SIZE, 72, v, SIZE, SIZE, 256, 256);
        var hammer = Icon.CRAFT_HAMMER.getBlitter().dest(bounds.x() + 1, bounds.y() + 1, 10, 10);
        if (!canPull) {
            hammer.color(0.45F, 0.45F, 0.45F);
        }
        hammer.blit(graphics);
        if (hovered) {
            var widgets = WcwtEmiRecipeHandler.collectRecipeWidgets(recipe);
            WcwtEmiRecipeHandler.renderMissingAndCraftableSlotOverlays(
                    WcwtEmiRecipeHandler.getRecipeInputSlots(recipe, widgets), graphics,
                    preview.missingSlots(), preview.craftableSlots());
        }
    }

    @Override
    public List<ClientTooltipComponent> getTooltip(int mouseX, int mouseY) {
        var preview = preview();
        List<Component> lines = preview == null || preview.inputCount() <= 0
                ? List.of(EmiRecipeHandler.NOT_ENOUGH_INGREDIENTS)
                : WcwtEmiRecipeHandler.createLockedGridTooltip(preview,
                        WcwtEmiRecipeHandler.getTransferMode(recipe) != appeng.parts.encoding.EncodingMode.CRAFTING);
        return lines.stream().map(Component::getVisualOrderText).map(ClientTooltipComponent::create).toList();
    }

    @Override
    public boolean mouseClicked(int mouseX, int mouseY, int button) {
        var menu = currentMenu();
        var preview = preview();
        if (button != 0 || menu == null || preview == null || !preview.anyResolved()) {
            return false;
        }
        if (!WcwtEmiRecipeHandler.pullToManualWorkspace(menu, recipe)) {
            return false;
        }
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        Screen screen = Minecraft.getInstance().screen;
        if (screen != null && !(screen instanceof WirelessComprehensiveWorkTerminalScreen)) {
            screen.onClose();
        }
        return true;
    }
}
