package com.lhy.wcwt.client;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.client.gui.me.common.MEStorageScreen;
import appeng.client.gui.me.common.Repo;
import appeng.client.gui.me.common.RepoSlot;
import appeng.client.gui.me.common.StackSizeRenderer;
import appeng.core.localization.ButtonToolTips;
import appeng.menu.SlotSemantic;
import appeng.menu.me.common.GridInventoryEntry;
import com.lhy.wcwt.client.gui.WcwtSlotBatch;
import com.lhy.wcwt.client.gui.panels.ExtendedPanelLayout.Rect;
import com.lhy.wcwt.compat.reflect.WcwtReflect;
import com.lhy.wcwt.menu.WcwtSlotSemantics;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** What this terminal adds to the item list of AE2: favorites, marks on ingredients that can be crafted, fast drawing. */
final class NetworkItems extends TerminalSection {
    private static final ResourceLocation STATES =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_states.png");
    private static final ResourceLocation BACKGROUND = ResourceLocation.fromNamespaceAndPath("ae2",
            "textures/guis/wcwt/wireless_comprehensive_work_terminal_gui.png");
    private static final Set<SlotSemantic> INGREDIENTS = Set.of(
            WcwtSlotSemantics.WCWT_PATTERN_CRAFTING_GRID, WcwtSlotSemantics.WCWT_PATTERN_PROCESSING_INPUTS,
            WcwtSlotSemantics.WCWT_PATTERN_SMITHING_ADDITION, WcwtSlotSemantics.WCWT_PATTERN_SMITHING_BASE,
            WcwtSlotSemantics.WCWT_PATTERN_SMITHING_TEMPLATE, WcwtSlotSemantics.WCWT_PATTERN_STONECUTTING_INPUT);

    private final Repo repo;
    private final Set<AEKey> craftable = new HashSet<>();
    private boolean craftableOutdated = true;
    private final List<Slot> drawnFavorites = new ArrayList<>();
    private boolean unfinished;
    private Rect pinnedRow = new Rect(7, 272, 324, 18);
    private @Nullable Boolean wasConnected;

    NetworkItems(WirelessComprehensiveWorkTerminalScreen screen, Repo repo) {
        super(screen);
        this.repo = repo;
        WcwtFavorites.ensureLoaded();
        repo.setUpdateViewListener(this::onViewChanged);
    }

    void init() {
        pinnedRow = widget("pinned_row_overlay", pinnedRow);
        craftableOutdated = true;
        var slots = menu.slots.stream().filter(RepoSlot.class::isInstance).toList();
        int columns = (int) slots.stream().takeWhile(slot -> slot.y == slots.getFirst().y).count();
        if (columns > 0) {
            repo.setRowSize(columns);
        }
    }

    /** Shows the same items as a screen that this one replaces. */
    void copyFrom(NetworkItems previous) {
        var entries = List.copyOf(previous.repo.getAllEntries());
        if (!entries.isEmpty()) {
            repo.setEnabled(menu.getLinkStatus().connected());
            repo.handleUpdate(true, entries);
            craftableOutdated = true;
        }
    }

    /** Has to be called once per frame. */
    void update() {
        WcwtFavorites.ensureLoaded();
        boolean connected = menu.getLinkStatus().connected();
        if (connected && Boolean.FALSE.equals(wasConnected)) {
            repo.updateView();
        }
        wasConnected = connected;
    }

    private void onViewChanged() {
        craftableOutdated = true;
        if (repo.isEnabled() && WcwtFavorites.isEnabled() && !WcwtFavorites.isEmpty()) {
            moveFavoritesToTop();
        }
        // The listener replaces the one of AE2, which does this.
        WcwtReflect.findDeclaredMethod(MEStorageScreen.class, "updateScrollbar")
                .ifPresent(method -> WcwtReflect.run(screen, method));
    }

    // Favorites

    private void moveFavoritesToTop() {
        @SuppressWarnings("unchecked")
        var view = (List<GridInventoryEntry>) WcwtReflect.findDeclaredField(Repo.class, "view")
                .flatMap(field -> WcwtReflect.readField(repo, field))
                .orElse(List.of());
        var favorites = new ArrayList<GridInventoryEntry>();
        var others = new ArrayList<GridInventoryEntry>(view.size());
        for (var entry : view) {
            (WcwtFavorites.isFavorited(entry.getWhat()) ? favorites : others).add(entry);
        }
        if (!favorites.isEmpty()) {
            view.clear();
            view.addAll(favorites);
            view.addAll(others);
        }
    }

    void toggleFavoritesFirst() {
        WcwtFavorites.setEnabled(!WcwtFavorites.isEnabled());
        repo.updateView();
    }

    /** Returns false if there is no item of the network in the slot. */
    boolean toggleFavorite(@Nullable Slot slot) {
        if (!(slot instanceof RepoSlot repoSlot) || repoSlot.getEntry() == null
                || repoSlot.getEntry().getWhat() == null) {
            return false;
        }
        WcwtFavorites.toggle(repoSlot.getEntry().getWhat());
        repo.updateView();
        return true;
    }

    private static boolean isFavorite(Slot slot) {
        return slot instanceof RepoSlot repoSlot && repoSlot.getEntry() != null
                && WcwtFavorites.isFavorited(repoSlot.getEntry().getWhat());
    }

    // Ingredients that can be crafted

    private Set<AEKey> craftable() {
        if (craftableOutdated) {
            craftableOutdated = false;
            craftable.clear();
            if (repo.isEnabled()) {
                for (var entry : repo.getAllEntries()) {
                    if (entry.isCraftable()) {
                        craftable.add(entry.getWhat());
                    }
                }
            }
        }
        return craftable;
    }

    private boolean isCraftableIngredient(Slot slot) {
        if (!slot.isActive() || !slot.hasItem() || !INGREDIENTS.contains(menu.getSlotSemantic(slot))
                || craftable().isEmpty()) {
            return false;
        }
        var stack = GenericStack.fromItemStack(slot.getItem());
        return stack != null && craftable().contains(stack.what());
    }

    List<Component> tooltip(Slot slot, List<Component> lines) {
        boolean craftable = isCraftableIngredient(slot);
        boolean favorite = isFavorite(slot);
        if (!craftable && !favorite) {
            return lines;
        }
        var result = new ArrayList<>(lines);
        if (craftable) {
            result.add(ButtonToolTips.Craftable.text().withStyle(ChatFormatting.DARK_GRAY));
        }
        if (favorite) {
            result.add(Component.translatable("gui.wcwt.favorite.marked").withStyle(ChatFormatting.GOLD));
        }
        return result;
    }

    // Drawing

    void renderBackground(GuiGraphics graphics) {
        if (repo.hasPinnedRow()) {
            graphics.blit(BACKGROUND, screen.getGuiLeft() + pinnedRow.left(), screen.getGuiTop() + pinnedRow.top(),
                    7, 307, pinnedRow.width(), pinnedRow.height(), 512, 512);
        }
    }

    /**
     * Draws a slot of the item list, or collects it to be drawn with the others.
     *
     * @param draw what AE2 does to draw the slot
     */
    void renderSlot(GuiGraphics graphics, Slot slot, Consumer<GuiGraphics> draw) {
        if (WcwtSlotBatch.isSupported()) {
            unfinished = true;
            var batch = WcwtSlotBatch.get();
            batch.collect(graphics, () -> draw.accept(batch));
        } else {
            draw.accept(graphics);
        }
        if (isFavorite(slot)) {
            unfinished = true;
            drawnFavorites.add(slot);
        }
    }

    /** Draws the slots collected since the last call. Has to be called before anything is drawn on top of them. */
    void finishSlots(GuiGraphics graphics) {
        if (!unfinished) {
            return;
        }
        unfinished = false;
        WcwtSlotBatch.get().draw();
        for (var slot : drawnFavorites) {
            renderFavoriteMark(graphics, slot);
        }
        drawnFavorites.clear();
    }

    /** Draws what has to be on top of the highlight of the slot under the mouse. */
    void renderOverHighlight(GuiGraphics graphics, Slot slot) {
        if (isFavorite(slot)) {
            renderFavoriteMark(graphics, slot);
        }
    }

    private static void renderFavoriteMark(GuiGraphics graphics, Slot slot) {
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(0, 0, 300);
        graphics.blit(STATES, slot.x, slot.y, 48, 32, 16, 16, 256, 256);
        pose.popPose();
    }

    void renderCraftableMark(GuiGraphics graphics, Slot slot) {
        if (isCraftableIngredient(slot)) {
            var pose = graphics.pose();
            pose.pushPose();
            pose.translate(0, 0, 100);
            StackSizeRenderer.renderSizeLabel(graphics, font(), slot.x - 11, slot.y - 11, "+", false);
            pose.popPose();
        }
    }
}
