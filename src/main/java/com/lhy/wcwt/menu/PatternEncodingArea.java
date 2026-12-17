package com.lhy.wcwt.menu;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.client.gui.Icon;
import appeng.core.definitions.AEItems;
import appeng.crafting.pattern.AEProcessingPattern;
import appeng.menu.SlotSemantic;
import appeng.menu.SlotSemantics;
import appeng.menu.slot.FakeSlot;
import appeng.menu.slot.PatternTermSlot;
import appeng.menu.slot.RestrictedInputSlot;
import appeng.parts.encoding.EncodingMode;
import appeng.parts.encoding.PatternEncodingLogic;
import appeng.util.ConfigInventory;
import com.lhy.wcwt.compat.AdvancedAePatternCompat;
import com.lhy.wcwt.compat.CompatErrors;
import com.lhy.wcwt.compat.UselessModCompat;
import com.lhy.wcwt.compat.WcwtPolymorphCompat;
import com.lhy.wcwt.helpers.WirelessComprehensiveWorkTerminalMenuHost;
import com.lhy.wcwt.network.PatternEncodingModePacket;
import com.lhy.wcwt.pattern.ProcessingStacks;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/**
 * The area in which patterns are encoded: the ingredients and products of the recipe, its preview, and the slots for
 * the blank and the encoded pattern. AE2 stores the contents in the terminal.
 */
final class PatternEncodingArea {
    private final WirelessComprehensiveWorkTerminalMenu menu;
    private final WirelessComprehensiveWorkTerminalMenuHost host;
    private final TerminalNetwork network;
    private final PatternEncodingLogic logic;
    private final PatternTermSlot previewSlot = new PatternTermSlot();
    private final RestrictedInputSlot blankSlot;
    private final RestrictedInputSlot encodedSlot;

    /** Client: what the server last sent. Loading a pattern from its slot also changes the logic of the client. */
    private EncodingMode clientMode = EncodingMode.PROCESSING;
    private boolean clientSubstitute;
    private boolean clientFluidSubstitute;

    private final StonecuttingRecipes stonecuttingRecipes = new StonecuttingRecipes();
    private @Nullable RecipeHolder<CraftingRecipe> craftingRecipe;
    private @Nullable Previewed previewed;
    private boolean mergeIngredients;
    /** What the ingredients were when they were last merged; this is checked every tick. */
    private @Nullable List<GenericStack> mergedIngredients;
    /** The recipe of Useless Mod that the contents come from. Its patterns have to name the recipe. */
    private @Nullable UselessModCompat.Selection omniversalRecipe;

    private record Previewed(EncodingMode mode, List<GenericStack> inputs, @Nullable ResourceLocation stonecutting,
                             Object loadedRecipes) {
    }

    /** A recipe that fits the contents. */
    private record Match(ResourceLocation recipe, ItemStack result, Supplier<ItemStack> pattern) {
    }

    record Encoded(ItemStack pattern, @Nullable ResourceLocation recipe) {
    }

    PatternEncodingArea(WirelessComprehensiveWorkTerminalMenu menu, WirelessComprehensiveWorkTerminalMenuHost host,
                        TerminalNetwork network) {
        this.menu = menu;
        this.host = host;
        this.network = network;
        this.logic = host.getLogic();
        this.mergeIngredients = host.isProcessingMaterialsMerge();
        this.clientSubstitute = logic.isSubstitution();
        this.clientFluidSubstitute = logic.isFluidSubstitution();

        var inputs = logic.getEncodedInputInv().createMenuWrapper();
        var outputs = logic.getEncodedOutputInv().createMenuWrapper();
        for (int i = 0; i < 9; i++) {
            addFakeSlot(new FakeSlot(inputs, i), WcwtSlotSemantics.WCWT_PATTERN_CRAFTING_GRID, true);
        }
        for (int i = 0; i < AEProcessingPattern.MAX_INPUT_SLOTS; i++) {
            addFakeSlot(new FakeSlot(inputs, i), WcwtSlotSemantics.WCWT_PATTERN_PROCESSING_INPUTS, false);
        }
        for (int i = 0; i < AEProcessingPattern.MAX_OUTPUT_SLOTS; i++) {
            var slot = new FakeSlot(outputs, i);
            if (i == 0) {
                slot.setIcon(Icon.BACKGROUND_PRIMARY_OUTPUT);
            }
            addFakeSlot(slot, WcwtSlotSemantics.WCWT_PATTERN_PROCESSING_OUTPUTS, false);
        }
        addFakeSlot(new FakeSlot(inputs, 0), WcwtSlotSemantics.WCWT_PATTERN_STONECUTTING_INPUT, true);
        addFakeSlot(new FakeSlot(inputs, 0), WcwtSlotSemantics.WCWT_PATTERN_SMITHING_TEMPLATE, true);
        addFakeSlot(new FakeSlot(inputs, 1), WcwtSlotSemantics.WCWT_PATTERN_SMITHING_BASE, true);
        addFakeSlot(new FakeSlot(inputs, 2), WcwtSlotSemantics.WCWT_PATTERN_SMITHING_ADDITION, true);

        previewSlot.setActive(false);
        menu.addWorkspaceSlot(previewSlot, WcwtSlotSemantics.WCWT_PATTERN_PREVIEW);

        blankSlot = new RestrictedInputSlot(RestrictedInputSlot.PlacableItemType.BLANK_PATTERN,
                logic.getBlankPatternInv(), 0);
        menu.addWorkspaceSlot(blankSlot, SlotSemantics.BLANK_PATTERN);

        encodedSlot = new RestrictedInputSlot(RestrictedInputSlot.PlacableItemType.ENCODED_PATTERN,
                logic.getEncodedPatternInv(), 0);
        encodedSlot.setStackLimit(1);
        encodedSlot.setIcon(null);
        menu.addWorkspaceSlot(encodedSlot, SlotSemantics.ENCODED_PATTERN);
    }

    private void addFakeSlot(FakeSlot slot, SlotSemantic semantic, boolean hideAmount) {
        slot.setHideAmount(hideAmount);
        menu.addWorkspaceSlot(slot, semantic);
    }

    /** The buttons only send requests to the server, so it has to answer with the result. */
    void syncOptions() {
        menu.sync(() -> logic.getMode().ordinal(), value -> clientMode = value >= 0
                && value < EncodingMode.values().length ? EncodingMode.values()[value] : EncodingMode.PROCESSING);
        menu.sync(() -> logic.isSubstitution() ? 1 : 0, value -> clientSubstitute = value != 0);
        menu.sync(() -> logic.isFluidSubstitution() ? 1 : 0, value -> clientFluidSubstitute = value != 0);
        menu.sync(() -> mergeIngredients ? 1 : 0, value -> mergeIngredients = value != 0);
    }

    Slot encodedSlot() {
        return encodedSlot;
    }

    EncodingMode mode() {
        return menu.isClientSide() ? clientMode : logic.getMode();
    }

    void setMode(EncodingMode mode) {
        if (mode != EncodingMode.PROCESSING) {
            omniversalRecipe = null;
        }
        if (menu.isClientSide()) {
            clientMode = mode;
            PacketDistributor.sendToServer(new PatternEncodingModePacket(menu.containerId, mode));
            return;
        }
        logic.setMode(mode);
        updatePreview(mode);
        menu.broadcastChanges();
    }

    boolean substitutes() {
        return menu.isClientSide() ? clientSubstitute : logic.isSubstitution();
    }

    void setSubstitute(boolean substitute) {
        logic.setSubstitution(substitute);
        menu.broadcastChanges();
    }

    boolean substitutesFluids() {
        return menu.isClientSide() ? clientFluidSubstitute : logic.isFluidSubstitution();
    }

    void setSubstituteFluids(boolean substitute) {
        logic.setFluidSubstitution(substitute);
        menu.broadcastChanges();
    }

    boolean mergesIngredients() {
        return mergeIngredients;
    }

    void setMergeIngredients(boolean merge) {
        mergeIngredients = merge;
        host.setProcessingMaterialsMerge(merge);
        mergeIngredients();
    }

    /** Players and recipe viewers can add an ingredient that is already there at any time. */
    void mergeIngredients() {
        if (!mergeIngredients || mode() != EncodingMode.PROCESSING) {
            return;
        }
        var inventory = logic.getEncodedInputInv();
        var inputs = stacksIn(inventory);
        if (inputs.equals(mergedIngredients)) {
            return;
        }
        var merged = ProcessingStacks.merge(inputs);
        while (merged.size() < inputs.size()) {
            merged.add(null);
        }
        // Writing can lead here again.
        mergedIngredients = merged;
        if (!merged.equals(inputs)) {
            write(inventory, merged);
        }
    }

    List<GenericStack> processingInputs() {
        return mode() == EncodingMode.PROCESSING ? stacksIn(logic.getEncodedInputInv()) : List.of();
    }

    List<GenericStack> processingOutputs() {
        return mode() == EncodingMode.PROCESSING ? stacksIn(logic.getEncodedOutputInv()) : List.of();
    }

    boolean canRotateOutputs() {
        return processingOutputs().stream().filter(Objects::nonNull).limit(2).count() > 1;
    }

    /** Changes the processing recipe. */
    void edit(UnaryOperator<ProcessingStacks> edit) {
        if (mode() != EncodingMode.PROCESSING) {
            return;
        }
        var stacks = new ProcessingStacks(processingInputs(), processingOutputs());
        var edited = edit.apply(stacks);
        if (edited != stacks) {
            write(logic.getEncodedInputInv(), edited.inputs());
            write(logic.getEncodedOutputInv(), edited.outputs());
        }
    }

    /** Empties the area. An encoded pattern becomes blank again. */
    void clear() {
        omniversalRecipe = null;
        eraseEncodedPattern();
        logic.getEncodedInputInv().clear();
        logic.getEncodedOutputInv().clear();
        updatePreview(mode());
        menu.broadcastChanges();
    }

    void eraseEncodedPattern() {
        var pattern = encodedSlot.getItem();
        if (PatternDetailsHelper.isEncodedPattern(pattern)) {
            encodedSlot.set(AEItems.BLANK_PATTERN.stack(pattern.getCount()));
        }
    }

    /** Takes over a recipe from a recipe viewer. */
    void setRecipe(EncodingMode mode, List<GenericStack> inputs, List<GenericStack> outputs,
                   @Nullable UselessModCompat.Selection omniversal) {
        logic.setMode(mode);
        write(logic.getEncodedInputInv(),
                mode == EncodingMode.PROCESSING && mergeIngredients ? ProcessingStacks.merge(inputs) : inputs);
        write(logic.getEncodedOutputInv(), outputs);
        omniversalRecipe = omniversal;
    }

    boolean fits(List<GenericStack> inputs, List<GenericStack> outputs) {
        return inputs.size() <= logic.getEncodedInputInv().size()
                && outputs.size() <= logic.getEncodedOutputInv().size();
    }

    List<RecipeHolder<StonecutterRecipe>> stonecuttingRecipes() {
        stonecuttingRecipes.setInput(logic.getEncodedInputInv().getKey(0) instanceof AEItemKey key ? key : null,
                level());
        var selected = logic.getStonecuttingRecipeId();
        if (selected != null && stonecuttingRecipes.indexOf(selected) < 0) {
            logic.setStonecuttingRecipeId(null);
        }
        return stonecuttingRecipes.list();
    }

    @Nullable
    ResourceLocation stonecuttingRecipeId() {
        return logic.getStonecuttingRecipeId();
    }

    void setStonecuttingRecipeId(@Nullable ResourceLocation id) {
        logic.setStonecuttingRecipeId(id);
        updatePreview(EncodingMode.STONECUTTING);
        menu.broadcastChanges();
    }

    /**
     * Shows what the contents make. The client asks for this every frame and the server after every slot change, and a
     * grid that matches nothing means searching all crafting recipes.
     */
    void refreshPreview(EncodingMode mode) {
        if (!previewInputs(mode).equals(previewed)) {
            updatePreview(mode);
        }
    }

    void updatePreview(EncodingMode mode) {
        previewed = previewInputs(mode);
        var match = match(mode);
        previewSlot.setResultItem(match == null ? ItemStack.EMPTY : match.result());
        previewSlot.setActive(mode != EncodingMode.PROCESSING);
    }

    private Previewed previewInputs(EncodingMode mode) {
        return new Previewed(mode, mode == EncodingMode.PROCESSING ? List.of() : stacksIn(logic.getEncodedInputInv()),
                logic.getStonecuttingRecipeId(), level().getRecipeManager().getRecipes());
    }

    @Nullable
    private Match match(EncodingMode mode) {
        return switch (mode) {
            case CRAFTING -> matchCrafting();
            case SMITHING_TABLE -> matchSmithing();
            case STONECUTTING -> matchStonecutting();
            case PROCESSING -> null;
        };
    }

    @Nullable
    private Match matchCrafting() {
        var ingredients = new ItemStack[9];
        for (int slot = 0; slot < ingredients.length; slot++) {
            var what = logic.getEncodedInputInv().getKey(slot);
            if (what != null && !(what instanceof AEItemKey)) {
                return null;
            }
            ingredients[slot] = what instanceof AEItemKey item ? item.toStack() : ItemStack.EMPTY;
        }
        var input = CraftingInput.of(3, 3, Arrays.asList(ingredients));
        if (input.isEmpty()) {
            craftingRecipe = null;
            return null;
        }
        var level = level();
        var last = craftingRecipe;
        if (last == null || !last.value().matches(input, level)
                || level.getRecipeManager().byKey(last.id()).orElse(null) != last) {
            craftingRecipe = WcwtPolymorphCompat.getCraftingRecipe(menu, input, level, menu.getPlayer()).orElse(null);
        }
        var recipe = craftingRecipe;
        if (recipe == null) {
            return null;
        }
        var result = recipe.value().assemble(input, level.registryAccess());
        return result.isEmpty() ? null : new Match(recipe.id(), result, () -> PatternDetailsHelper
                .encodeCraftingPattern(recipe, ingredients, result, logic.isSubstitution(),
                        logic.isFluidSubstitution()));
    }

    @Nullable
    private Match matchSmithing() {
        var inputs = logic.getEncodedInputInv();
        if (!(inputs.getKey(0) instanceof AEItemKey template) || !(inputs.getKey(1) instanceof AEItemKey base)
                || !(inputs.getKey(2) instanceof AEItemKey addition)) {
            return null;
        }
        var input = new SmithingRecipeInput(template.toStack(), base.toStack(), addition.toStack());
        var recipe = WcwtPolymorphCompat.getSmithingRecipe(menu, input, level(), menu.getPlayer()).orElse(null);
        if (recipe == null) {
            return null;
        }
        var result = recipe.value().assemble(input, level().registryAccess());
        return result.isEmpty() ? null : new Match(recipe.id(), result, () -> PatternDetailsHelper
                .encodeSmithingTablePattern(recipe, template, base, addition, AEItemKey.of(result),
                        logic.isSubstitution()));
    }

    @Nullable
    private Match matchStonecutting() {
        var recipes = stonecuttingRecipes();
        int selected = stonecuttingRecipes.indexOf(logic.getStonecuttingRecipeId());
        if (selected < 0 || !(logic.getEncodedInputInv().getKey(0) instanceof AEItemKey input)) {
            return null;
        }
        var recipe = recipes.get(selected);
        var result = recipe.value().getResultItem(level().registryAccess()).copy();
        return result.isEmpty() ? null : new Match(recipe.id(), result, () -> PatternDetailsHelper
                .encodeStonecuttingPattern(recipe, input, AEItemKey.of(result), logic.isSubstitution()));
    }

    boolean hasOmniversalRecipe() {
        return omniversalRecipe != null;
    }

    void forgetOmniversalRecipe() {
        omniversalRecipe = null;
    }

    /** Makes a pattern of the contents without using up a blank one, or returns null if they are no recipe. */
    @Nullable
    Encoded encode(EncodingMode mode) {
        if (mode != EncodingMode.PROCESSING) {
            var match = match(mode);
            return match == null ? null : new Encoded(match.pattern().get(), match.recipe());
        }
        var stacks = new ProcessingStacks(stacksIn(logic.getEncodedInputInv()), stacksIn(logic.getEncodedOutputInv()));
        if (!stacks.isEncodable()) {
            return null;
        }
        ItemStack pattern = omniversalRecipe != null ? null : AdvancedAePatternCompat.encodeProcessingPattern(
                encodedSlot.getItem(), stacks.inputs(), stacks.outputs(), level());
        if (pattern == null || pattern.isEmpty()) {
            pattern = PatternDetailsHelper.encodeProcessingPattern(stacks.inputs(), stacks.outputs());
        }
        if (omniversalRecipe != null && !pattern.isEmpty()) {
            pattern = UselessModCompat.encode(pattern, omniversalRecipe, level());
        }
        return pattern.isEmpty() ? null : new Encoded(pattern, null);
    }

    /** Uses up the pattern in the slot for the encoded pattern or else a blank one. Returns false if there is none. */
    boolean takeBlankPattern() {
        var present = encodedSlot.getItem();
        if (!present.isEmpty()) {
            return PatternDetailsHelper.isEncodedPattern(present) || AEItems.BLANK_PATTERN.is(present);
        }
        return useBlankPattern();
    }

    boolean useBlankPattern() {
        var blank = blankSlot.getItem();
        if (!AEItems.BLANK_PATTERN.is(blank)) {
            return false;
        }
        blankSlot.set(blank.copyWithCount(blank.getCount() - 1));
        return true;
    }

    /** Fills up the blank patterns from the network. */
    void refillBlankPatterns() {
        var present = blankSlot.getItem();
        var blank = AEItems.BLANK_PATTERN.stack();
        int space = Math.min(logic.getBlankPatternInv().getSlotLimit(0), blank.getMaxStackSize()) - present.getCount();
        if (space <= 0 || !present.isEmpty() && !AEItems.BLANK_PATTERN.is(present)) {
            return;
        }
        try {
            int extracted = (int) network.extract(AEItemKey.of(blank), space);
            if (extracted > 0) {
                blankSlot.set(blank.copyWithCount(present.getCount() + extracted));
                // Otherwise the item list lags behind and looks disconnected until the next full update.
                menu.forceInventorySyncOnNextBroadcast();
            }
        } catch (RuntimeException e) {
            CompatErrors.report("take blank patterns from the network", e);
        }
    }

    /** Puts blank patterns back, all of them or none. */
    boolean returnBlankPatterns(int count) {
        if (count <= 0) {
            return true;
        }
        var blanks = AEItems.BLANK_PATTERN.stack(count);
        var key = AEItemKey.of(blanks);
        int fitsInSlot = blankSlot.mayPlace(blanks)
                ? Math.max(0, blankSlot.getMaxStackSize(blanks) - blankSlot.getItem().getCount()) : 0;
        // If only a part were returned, the caller would keep the encoded pattern as well.
        if (count > fitsInSlot && !network.canInsert(key, count - fitsInSlot)) {
            return false;
        }
        if (fitsInSlot > 0) {
            blanks = blankSlot.safeInsert(blanks);
        }
        network.insert(key, blanks.getCount());
        return true;
    }

    private Level level() {
        return menu.getPlayer().level();
    }

    private static List<GenericStack> stacksIn(ConfigInventory inventory) {
        var stacks = new ArrayList<GenericStack>(inventory.size());
        for (int i = 0; i < inventory.size(); i++) {
            stacks.add(inventory.getStack(i));
        }
        return stacks;
    }

    private static void write(ConfigInventory inventory, List<GenericStack> stacks) {
        inventory.beginBatch();
        try {
            for (int i = 0; i < inventory.size(); i++) {
                inventory.setStack(i, i < stacks.size() ? stacks.get(i) : null);
            }
        } finally {
            inventory.endBatch();
        }
    }
}
