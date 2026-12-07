package com.lhy.wcwt.compat;

import appeng.parts.encoding.EncodingMode;
import com.lhy.wcwt.compat.minecraft.world.item.crafting.RecipeHolder;
import com.lhy.wcwt.compat.minecraft.world.item.crafting.SingleRecipeInput;
import com.lhy.wcwt.config.WcwtClientConfig;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.lhy.wcwt.network.ManualStonecutterRecipePacket;
import com.lhy.wcwt.network.ManualWorkspaceModePacket;
import com.lhy.wcwt.network.ModNetworking;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class WcwtManualWorkspaceRecipeSwitch {
    private WcwtManualWorkspaceRecipeSwitch() {
    }

    public static void switchForTransfer(WirelessComprehensiveWorkTerminalMenu menu, EncodingMode encodingMode) {
        if (!WcwtClientConfig.autoSwitchManualWorkspaceOnRecipeTransfer()) {
            return;
        }
        forceSwitchForTransfer(menu, encodingMode);
    }

    /** 拉取材料到手动工作区时必须切到对应工作区，不受「自动切换」设置影响。 */
    public static void forceSwitchForTransfer(WirelessComprehensiveWorkTerminalMenu menu, EncodingMode encodingMode) {
        var target = targetMode(encodingMode);
        if (target == null || menu.getManualWorkspaceMode() == target) {
            return;
        }
        menu.setManualWorkspaceMode(target);
        ModNetworking.sendToServer(new ManualWorkspaceModePacket(target.ordinal()));
    }

    public static void selectManualStonecutterRecipe(WirelessComprehensiveWorkTerminalMenu menu,
                                                     @Nullable ResourceLocation recipeId) {
        if (recipeId == null
                || menu.getManualWorkspaceMode() != WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.STONECUTTER) {
            return;
        }
        ModNetworking.sendToServer(new ManualStonecutterRecipePacket(recipeId));
    }

    @Nullable
    public static ResourceLocation resolveStonecutterRecipeId(@Nullable Level level,
                                                              @Nullable Object recipeObj,
                                                              @Nullable ResourceLocation candidateId,
                                                              @Nullable ItemStack inputStack,
                                                              @Nullable ItemStack outputStack) {
        if (recipeObj instanceof RecipeHolder<?> holder && holder.value() instanceof StonecutterRecipe) {
            return holder.id();
        }
        if (recipeObj instanceof StonecutterRecipe directRecipe) {
            return directRecipe.getId();
        }
        if (level == null) {
            return null;
        }
        var recipeManager = level.getRecipeManager();
        if (candidateId != null) {
            var byKey = recipeManager.byKey(candidateId);
            if (byKey.isPresent() && byKey.get() instanceof StonecutterRecipe) {
                return byKey.get().getId();
            }
        }
        if (inputStack != null && !inputStack.isEmpty() && outputStack != null && !outputStack.isEmpty()) {
            var recipes = recipeManager.getRecipesFor(
                    RecipeType.STONECUTTING, new SingleRecipeInput(inputStack.copyWithCount(1)), level);
            for (var recipe : recipes) {
                ItemStack result = recipe.getResultItem(level.registryAccess());
                if (ItemStack.isSameItemSameTags(result, outputStack)) {
                    return recipe.getId();
                }
            }
        }
        return null;
    }

    @Nullable
    private static WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode targetMode(EncodingMode encodingMode) {
        return switch (encodingMode) {
            case SMITHING_TABLE -> WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.SMITHING;
            case STONECUTTING -> WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.STONECUTTER;
            case CRAFTING, PROCESSING -> WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.CRAFTING;
        };
    }
}
