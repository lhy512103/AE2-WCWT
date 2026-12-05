package com.lhy.wcwt.compat.jei;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;


import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;

import appeng.api.stacks.AEItemKey;
import appeng.core.localization.ItemModText;
import appeng.menu.me.common.MEStorageMenu;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;

import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.lhy.wcwt.network.WcwtPullRecipeInputsPacket;
import com.lhy.wcwt.network.WcwtPullRecipeInputsPacket.RequestedIngredient;
import com.lhy.wcwt.compat.Ae2HelpersCompat;
import com.lhy.wcwt.compat.WcwtManualWorkspaceRecipeSwitch;
import com.lhy.wcwt.compat.WcwtRecipeTransferCommon;
import com.lhy.wcwt.client.WcwtFavorites;
import com.lhy.wcwt.config.WcwtClientConfig;
import com.lhy.wcwt.pull.WcwtIngredientPriorities;
import com.lhy.wcwt.pull.WcwtStackMatching;
import appeng.parts.encoding.EncodingMode;

/** JEI 锤子按钮从 ME 拉配方原料；编码逻辑见 {@link WcwtRecipeTransferHandler}。 */
public final class WcwtPullRecipeTransfer {

    private WcwtPullRecipeTransfer() {
    }

    public static IRecipeTransferError transfer(WirelessComprehensiveWorkTerminalMenu menu, Object recipeIgnored,
            IRecipeSlotsView recipeSlots, Player player,
            boolean maxTransfer, boolean doTransfer, IRecipeTransferHandlerHelper transferHelper,
            boolean allowShiftMaxTransfer) {
        if (WcwtRecipeTransferHandler.shouldSkipTransferAnalysis(recipeIgnored)) {
            return null;
        }
        boolean effectiveMaxTransfer = allowShiftMaxTransfer && (maxTransfer || Minecraft.getInstance().hasShiftDown());
        boolean craftMissing = Minecraft.getInstance().hasControlDown();

        if (!doTransfer) {
            if (hasAnyInput(recipeSlots)) {
                return new TerminalPullTransferError(
                        findTransferPreview(menu, recipeSlots, allowShiftMaxTransfer), craftMissing,
                        allowShiftMaxTransfer);
            }
            return null;
        }

        List<RequestedIngredient> requestedIngredients = collectRequestedIngredients(menu, recipeSlots,
                allowShiftMaxTransfer);
        if (menu.getManualWorkspaceMode() == WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.CRAFTING
                && WcwtRecipeTransferHandler.getTransferMode(recipeIgnored, recipeSlots) == EncodingMode.PROCESSING) {
            requestedIngredients = mergeProcessingIngredients(requestedIngredients);
        }
        if (requestedIngredients.isEmpty()) {
            return transferHelper.createUserErrorWithTooltip(
                    Component.translatable("message.wcwt.pull_no_inputs"));
        }

        com.lhy.wcwt.network.WcwtPackets.sendToServer(new WcwtPullRecipeInputsPacket(effectiveMaxTransfer, craftMissing, requestedIngredients,
                menu.getManualWorkspaceMode().ordinal()));
        if (menu.getManualWorkspaceMode() == WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.STONECUTTER) {
            ItemStack firstInput = requestedIngredients.isEmpty() || requestedIngredients.getFirst().alternatives().isEmpty()
                    ? ItemStack.EMPTY
                    : requestedIngredients.getFirst().alternatives().getFirst();
            ItemStack firstOutput = firstDisplayedStack(recipeSlots.getSlotViews(RecipeIngredientRole.OUTPUT));
            var stonecutterRecipeId = WcwtManualWorkspaceRecipeSwitch.resolveStonecutterRecipeId(
                    player.level(), recipeIgnored, null, firstInput, firstOutput);
            WcwtManualWorkspaceRecipeSwitch.selectManualStonecutterRecipe(menu, stonecutterRecipeId);
        }
        if (craftMissing && WcwtRecipeTransferHandler.getTransferMode(recipeIgnored, recipeSlots) == EncodingMode.CRAFTING) {
            Recipe<?> recipe = recipeIgnored instanceof RecipeHolder<?> holder ? holder.value()
                    : recipeIgnored instanceof Recipe<?> direct ? direct
                    : null;
            Ae2HelpersCompat.watchMissingCraftingSlots(menu, recipe);
        }
        return null;
    }

    public static boolean hasPullableInputs(IRecipeSlotsView recipeSlots) {
        return hasAnyInput(recipeSlots);
    }

    public static boolean canActivate(IRecipeTransferError error) {
        return error instanceof TerminalPullTransferError pull && !pull.allMissing();
    }

    private static List<RequestedIngredient> collectRequestedIngredients(WirelessComprehensiveWorkTerminalMenu menu,
                                                                         IRecipeSlotsView recipeSlots,
                                                                         boolean processing) {
        List<IRecipeSlotView> inputs = recipeSlots.getSlotViews(RecipeIngredientRole.INPUT);
        List<RequestedIngredient> result = new ArrayList<>();
        for (int slotIndex = 0; slotIndex < inputs.size(); slotIndex++) {
            IRecipeSlotView slotView = inputs.get(slotIndex);
            if (!hasItemStack(slotView)) {
                continue;
            }
            RequestedIngredient ingredient = toRequestedIngredient(menu, slotView, slotIndex, processing);
            if (!ingredient.alternatives().isEmpty()) {
                result.add(ingredient);
            }
        }
        return result;
    }

    private static List<RequestedIngredient> mergeProcessingIngredients(List<RequestedIngredient> ingredients) {
        List<RequestedIngredient> merged = new ArrayList<>();
        for (RequestedIngredient ingredient : ingredients) {
            if (ingredient.alternatives().isEmpty()) {
                continue;
            }
            ItemStack representative = ingredient.alternatives().getFirst();
            boolean mergedExisting = false;
            for (int i = 0; i < merged.size(); i++) {
                RequestedIngredient existing = merged.get(i);
                if (ItemStack.isSameItemSameComponents(existing.alternatives().getFirst(), representative)) {
                    merged.set(i, new RequestedIngredient(existing.alternatives(),
                            existing.count() + ingredient.count(), -1));
                    mergedExisting = true;
                    break;
                }
            }
            if (!mergedExisting) {
                merged.add(new RequestedIngredient(ingredient.alternatives(), ingredient.count(), -1));
            }
        }
        return merged;
    }

    private static final byte MISSING = 1;
    private static final byte CRAFTABLE = 2;

    /** 库存/可合成变化无显式版本号，用每槽 tick TTL 兜底刷新（0.5s）。 */
    private static final long PREVIEW_TTL_TICKS = 10L;

    private static final Map<IRecipeSlotsView, CachedPreview> PREVIEW_CACHE = new WeakHashMap<>();

    private record CachedPreview(byte[] flags, boolean anyResolved, int invHash, long computedAtTick,
            boolean processing) {
    }

    /**
     * JEI 每 tick（每个屏上布局）都会调一次 doTransfer=false 预览且不缓存，故按 {@link IRecipeSlotsView}
     * 对象身份（{@code RecipeLayout} 每 tick 返回同一实例）缓存判定：背包未变且未超 TTL 时直接复用，
     * 避开重复的 {@code Ingredient.of} 候选展开 / 全背包扫描 / {@code getByIngredient}。
     * 缓存只存每槽判定位，高亮用的 slotView 取自当次调用，避免过期引用画错位与 WeakHashMap key 被 pin。
     */
    private static PreviewSlots findTransferPreview(MEStorageMenu container, IRecipeSlotsView recipeSlots,
            boolean processing) {
        List<IRecipeSlotView> inputs = collectInputSlots(recipeSlots);

        int invHash = playerInventoryHash(container);
        long tick = currentClientTick();

        CachedPreview cached = PREVIEW_CACHE.get(recipeSlots);
        if (cached != null
                && cached.flags.length == inputs.size()
                && cached.invHash == invHash
                && cached.processing == processing
                && tick - cached.computedAtTick < PREVIEW_TTL_TICKS) {
            return assemble(inputs, cached.flags, cached.anyResolved);
        }

        byte[] flags = new byte[inputs.size()];
        boolean anyResolved = computeFlags(container, inputs, flags, processing);
        PREVIEW_CACHE.put(recipeSlots, new CachedPreview(flags, anyResolved, invHash, tick, processing));
        return assemble(inputs, flags, anyResolved);
    }

    private static boolean computeFlags(MEStorageMenu container, List<IRecipeSlotView> inputs, byte[] flags,
            boolean processing) {
        var reservedTerminalAmounts = new Object2IntOpenHashMap<AEItemKey>();
        var playerInv = container.getPlayerInventory();
        int invSize = net.minecraft.world.entity.player.Inventory.INVENTORY_SIZE;
        var reservedPlayerItems = new int[invSize];
        var repoIndex = WcwtStackMatching.ClientRepoIndex.of(container);
        boolean anyResolved = false;

        for (int idx = 0; idx < inputs.size(); idx++) {
            IRecipeSlotView slotView = inputs.get(idx);
            List<ItemStack> alternatives = narrowSpecificAlternativesToDisplayed(getAlternativeStacks(slotView));
            if (alternatives.isEmpty()) {
                continue;
            }
            Ingredient ingredient = com.lhy.wcwt.pull.WcwtMeIngredientExtraction.ingredientFromItemStacks(alternatives);
            if (ingredient == null) {
                continue;
            }

            int maxStackSize = alternatives.stream().mapToInt(ItemStack::getMaxStackSize).max().orElse(64);
            int requiredCount = processing
                    ? Math.max(1, Math.min(getDisplayedStack(slotView).getCount(), maxStackSize))
                    : 1;
            int remaining = requiredCount;
            boolean craftable = false;

            for (int slot = 0; slot < invSize && remaining > 0; slot++) {
                if (container.isPlayerInventorySlotLocked(slot)) {
                    continue;
                }

                var stack = playerInv.getItem(slot);
                int available = stack.getCount() - reservedPlayerItems[slot];
                if (available <= 0 || !WcwtStackMatching.matchesAnyAlternative(stack, alternatives, ingredient)) {
                    continue;
                }
                int reserved = Math.min(available, remaining);
                reservedPlayerItems[slot] += reserved;
                remaining -= reserved;
                anyResolved = true;
            }

            int terminalReserved = WcwtStackMatching.reserveFromIndex(repoIndex, alternatives, ingredient,
                    reservedTerminalAmounts, remaining);
            remaining -= terminalReserved;
            anyResolved |= terminalReserved > 0;

            if (remaining > 0
                    && WcwtStackMatching.hasCraftableFromIndex(repoIndex, alternatives, ingredient)) {
                craftable = true;
                anyResolved = true;
                remaining = 0;
            }

            byte f = 0;
            if (remaining > 0) {
                f |= MISSING;
            }
            if (craftable) {
                f |= CRAFTABLE;
            }
            flags[idx] = f;
        }

        return anyResolved;
    }

    private static PreviewSlots assemble(List<IRecipeSlotView> inputs, byte[] flags, boolean anyResolved) {
        List<IRecipeSlotView> missingSlots = new ArrayList<>();
        List<IRecipeSlotView> craftableSlots = new ArrayList<>();
        for (int i = 0; i < inputs.size(); i++) {
            byte f = flags[i];
            if ((f & MISSING) != 0) {
                missingSlots.add(inputs.get(i));
            }
            if ((f & CRAFTABLE) != 0) {
                craftableSlots.add(inputs.get(i));
            }
        }
        return new PreviewSlots(missingSlots, craftableSlots, anyResolved);
    }

    private static int playerInventoryHash(MEStorageMenu container) {
        var playerInv = container.getPlayerInventory();
        int invSize = net.minecraft.world.entity.player.Inventory.INVENTORY_SIZE;
        int h = 1;
        for (int slot = 0; slot < invSize; slot++) {
            var stack = playerInv.getItem(slot);
            long stackHash = stack.isEmpty() ? 0L : ItemStack.hashItemAndComponents(stack);
            h = 31 * h + Long.hashCode(stackHash);
            h = 31 * h + stack.getCount();
            h = 31 * h + (container.isPlayerInventorySlotLocked(slot) ? 1 : 0);
        }
        return h;
    }

    private static long currentClientTick() {
        var level = Minecraft.getInstance().level;
        return level != null ? level.getGameTime() : 0L;
    }

    private static List<IRecipeSlotView> collectInputSlots(IRecipeSlotsView recipeSlots) {
        return recipeSlots.getSlotViews(RecipeIngredientRole.INPUT).stream()
                .filter(WcwtPullRecipeTransfer::hasItemStack)
                .toList();
    }

    private static boolean hasAnyInput(IRecipeSlotsView recipeSlots) {
        return recipeSlots.getSlotViews(RecipeIngredientRole.INPUT).stream()
                .anyMatch(WcwtPullRecipeTransfer::hasItemStack);
    }

    private static boolean hasItemStack(IRecipeSlotView slotView) {
        return slotView.getDisplayedItemStack().isPresent() || slotView.getItemStacks().findAny().isPresent();
    }

    private static RequestedIngredient toRequestedIngredient(WirelessComprehensiveWorkTerminalMenu menu,
                                                             IRecipeSlotView slotView,
                                                              int slotIndex,
                                                              boolean processing) {
        List<ItemStack> alternatives = chooseRequestedAlternative(menu, slotView);
        int count = processing ? Math.max(getDisplayedStack(slotView).getCount(), 1) : 1;
        return new RequestedIngredient(alternatives, count, slotIndex);
    }

    private static List<ItemStack> chooseRequestedAlternative(WirelessComprehensiveWorkTerminalMenu menu,
                                                              IRecipeSlotView slotView) {
        List<ItemStack> visibleAlternatives = narrowSpecificAlternativesToDisplayed(getAlternativeStacks(slotView));
        if (visibleAlternatives.isEmpty()) {
            return List.of();
        }
        Ingredient ingredient = com.lhy.wcwt.pull.WcwtMeIngredientExtraction.ingredientFromItemStacks(visibleAlternatives);
        if (ingredient == null) {
            return List.of();
        }
        var priorityContext = WcwtIngredientPriorities.createContext(menu, Map.of(), getWcwtFavoritePriorities());
        ItemStack best = WcwtRecipeTransferCommon.chooseFavoritedItem(
                ingredient, visibleAlternatives, priorityContext.favoritePriorities());
        if (best.isEmpty()) {
            best = WcwtIngredientPriorities.chooseBestItem(priorityContext, ingredient, visibleAlternatives);
        }
        return orderAlternativesWithPreferredFirst(priorityContext, best, visibleAlternatives);
    }

    private static List<ItemStack> getAlternativeStacks(IRecipeSlotView slotView) {
        var unique = new WcwtStackMatching.UniqueStacks();
        ItemStack displayed = getDisplayedStack(slotView);
        if (!displayed.isEmpty()) {
            unique.add(displayed.copy());
        }
        slotView.getItemStacks()
                .filter(stack -> !stack.isEmpty())
                .forEach(stack -> unique.add(stack.copy()));
        return unique.list();
    }

    private static List<ItemStack> narrowSpecificAlternativesToDisplayed(List<ItemStack> alternatives) {
        if (!WcwtStackMatching.requiresExactItemKeyMatch(alternatives)) {
            return alternatives;
        }
        // Collect all alternatives with specific NBT data
        List<ItemStack> specific = new ArrayList<>();
        for (ItemStack alt : alternatives) {
            if (alt != null && !alt.isEmpty() && WcwtStackMatching.hasSpecificData(alt)) {
                specific.add(alt.copy());
            }
        }
        if (!specific.isEmpty()) {
            return specific;
        }
        // Fallback: no specific-alternatives found, return first non-empty
        for (ItemStack alternative : alternatives) {
            if (alternative != null && !alternative.isEmpty()) {
                return List.of(alternative.copy());
            }
        }
        return List.of();
    }

    private static List<ItemStack> orderAlternativesWithPreferredFirst(
            WcwtIngredientPriorities.PriorityContext priorityContext,
            ItemStack preferred,
            List<ItemStack> alternatives) {
        var unique = new WcwtStackMatching.UniqueStacks();
        if (!preferred.isEmpty()) {
            unique.add(preferred.copy());
        }
        for (ItemStack alternative : WcwtIngredientPriorities.sortItemAlternatives(priorityContext, alternatives)) {
            unique.add(alternative.copy());
        }
        return unique.list();
    }

    private static Map<appeng.api.stacks.AEKey, Integer> getWcwtFavoritePriorities() {
        if (!WcwtClientConfig.preferWcwtFavoritesForRecipeTransfer()) {
            return Map.of();
        }
        var favorites = WcwtFavorites.getFavoritedKeys();
        if (favorites.isEmpty()) {
            return Map.of();
        }
        Map<appeng.api.stacks.AEKey, Integer> priorities = new java.util.LinkedHashMap<>(favorites.size());
        int index = 0;
        for (appeng.api.stacks.AEKey key : favorites) {
            if (key != null) {
                priorities.putIfAbsent(key, index);
            }
            index++;
        }
        return priorities;
    }

    private static ItemStack firstDisplayedStack(List<IRecipeSlotView> slotViews) {
        for (IRecipeSlotView slotView : slotViews) {
            ItemStack stack = getDisplayedStack(slotView);
            if (!stack.isEmpty()) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static ItemStack getDisplayedStack(IRecipeSlotView slotView) {
        return slotView.getDisplayedItemStack()
                .or(() -> slotView.getItemStacks().findFirst())
                .orElse(ItemStack.EMPTY);
    }

    private record PreviewSlots(List<IRecipeSlotView> missingSlots, List<IRecipeSlotView> craftableSlots, boolean anyResolved) {
        public boolean anyMissing() {
            return !missingSlots.isEmpty();
        }

        public boolean anyCraftable() {
            return !craftableSlots.isEmpty();
        }

        public boolean anyMissingOrCraftable() {
            return anyMissing() || anyCraftable();
        }

        public boolean canIgnoreMissing() {
            return anyMissing() && anyResolved;
        }

    }

    private static final class TerminalPullTransferError implements IRecipeTransferError {
        private static final int RED_SLOT_HIGHLIGHT_COLOR = 0x66FF0000;
        private static final int BLUE_SLOT_HIGHLIGHT_COLOR = 0x400000FF;
        private static final int BLUE_BUTTON_HIGHLIGHT_COLOR = 0x804545FF;
        private static final int ORANGE_BUTTON_HIGHLIGHT_COLOR = 0x80FFA500;

        private final PreviewSlots preview;
        private final boolean craftMissing;
        private final boolean allowShiftMaxTransfer;

        private TerminalPullTransferError(PreviewSlots preview, boolean craftMissing, boolean allowShiftMaxTransfer) {
            this.preview = preview;
            this.craftMissing = craftMissing;
            this.allowShiftMaxTransfer = allowShiftMaxTransfer;
        }


        @Override
        public Type getType() {
            return Type.COSMETIC;
        }

        @Override
        public int getButtonHighlightColor() {
            if (!preview.anyMissingOrCraftable()) {
                return 0;
            }
            return preview.anyMissing() ? ORANGE_BUTTON_HIGHLIGHT_COLOR : BLUE_BUTTON_HIGHLIGHT_COLOR;
        }

        @Override
        public void showError(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, IRecipeSlotsView recipeSlotsView, int recipeX, int recipeY) {
            var poseStack = guiGraphics.pose();
            poseStack.pushMatrix();
            try {
                poseStack.translate(recipeX, recipeY);
                for (IRecipeSlotView slotView : preview.missingSlots()) {
                    slotView.drawHighlight(guiGraphics, RED_SLOT_HIGHLIGHT_COLOR);
                }
                for (IRecipeSlotView slotView : preview.craftableSlots()) {
                    if (!preview.missingSlots().contains(slotView)) {
                        slotView.drawHighlight(guiGraphics, BLUE_SLOT_HIGHLIGHT_COLOR);
                    }
                }
            } finally {
                poseStack.popMatrix();
            }
        }

        @Override
        public void getTooltip(ITooltipBuilder tooltip) {
            tooltip.add(ItemModText.MOVE_ITEMS.text());
            if (preview.anyCraftable()) {
                var line = craftMissing ? ItemModText.WILL_CRAFT.text() : ItemModText.CTRL_CLICK_TO_CRAFT.text();
                tooltip.add(line.withStyle(ChatFormatting.BLUE));
            }
            if (preview.anyMissing()) {
                var line = preview.canIgnoreMissing() ? ItemModText.MISSING_ITEMS.text() : ItemModText.NO_ITEMS.text();
                tooltip.add(line.withStyle(ChatFormatting.RED));
            }
            if (allowShiftMaxTransfer) {
                tooltip.add(Component.translatable("message.wcwt.pull_shift_hint").withStyle(ChatFormatting.GRAY));
            }
        }

        @Override
        public int getMissingCountHint() {
            return 0;
        }

        private boolean allMissing() {
            return preview.anyMissing() && !preview.anyResolved;
        }
    }
}
