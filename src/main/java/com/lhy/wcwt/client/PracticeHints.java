package com.lhy.wcwt.client;

import appeng.api.stacks.AEItemKey;
import appeng.client.gui.me.common.RepoSlot;
import appeng.core.definitions.AEItems;
import appeng.menu.SlotSemantic;
import appeng.menu.SlotSemantics;
import appeng.parts.encoding.EncodingMode;
import com.lhy.wcwt.client.gui.WcwtPracticeOverlay.Hint;
import com.lhy.wcwt.client.gui.panels.ExtendedPanelLayout.Rect;
import com.lhy.wcwt.menu.WcwtSlotSemantics;
import com.lhy.wcwt.practice.WcwtPractice;
import com.lhy.wcwt.practice.WcwtPracticeStep;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/** Finds what the player has to click next in the practice room. */
final class PracticeHints extends TerminalSection {
    private static final int MARGIN = 2;

    private final AbstractWidget guideButton;

    PracticeHints(WirelessComprehensiveWorkTerminalScreen screen, AbstractWidget guideButton) {
        super(screen);
        this.guideButton = guideButton;
    }

    Hint of(WcwtPracticeStep step) {
        var toolbar = screen.providers().toolbar();
        return switch (step) {
            case TAKE_LOG -> new Hint("action.take_log", around(find(slot -> slot instanceof RepoSlot repoSlot
                    && repoSlot.getEntry() != null && AEItemKey.of(Items.OAK_LOG).equals(repoSlot.getEntry().getWhat()))));
            case RETURN_LOG -> new Hint("action.return_log", around(inInventory(Items.OAK_LOG)));
            case FILL_INPUT -> fill(WcwtSlotSemantics.WCWT_PATTERN_PROCESSING_INPUTS, Items.RAW_COPPER, 1, "action.fill_input");
            case FILL_OUTPUT -> fill(WcwtSlotSemantics.WCWT_PATTERN_PROCESSING_OUTPUTS, Items.COPPER_INGOT, 2, "action.fill_output");
            case ENCODE_MANUAL, LOAD_AUTO_BLANK, LOAD_MAPPING_BLANK -> encode();
            case UPLOAD_MANUAL -> new Hint("action.manual_upload", uploadTarget());
            case ENABLE_UPLOAD -> new Hint("action.enable_upload",
                    onScreen(toolbar.rect(ProviderToolbar.Button.AUTO_UPLOAD), MARGIN));
            case TRANSFER_IRON, TRANSFER_GOLD, TRANSFER_AGAIN -> WcwtPracticeClient.recipeSearchHint(step);
            case ENCODE_IRON, ENCODE_GOLD -> new Hint("action.encode_upload", around(screen.encoding().encodeButton()),
                    WcwtPracticeClient.state().target());
            case SAVE_MAPPING -> toolbar.mappingText().strip().equals(WcwtPractice.SECOND_PROVIDER)
                    ? new Hint("action.add_mapping", onScreen(toolbar.rect(ProviderToolbar.Button.ADD_MAPPING), MARGIN))
                    : new Hint("action.type_mapping", onScreen(toolbar.mappingRect(), MARGIN), WcwtPractice.SECOND_PROVIDER);
            case FINISHED, FINISHED_BASIC -> new Hint("action.finish", guideButton());
            case INACTIVE -> new Hint(Component.empty(), null, null);
        };
    }

    @Nullable
    Rect2i guideButton() {
        return around(guideButton);
    }

    /** @param inventorySlot where the item belongs in the inventory of the player */
    private Hint fill(SlotSemantic target, Item item, int inventorySlot, String hint) {
        if (screen.encoding().mode() != EncodingMode.PROCESSING) {
            return new Hint("action.processing", around(screen.encoding().tab(EncodingMode.PROCESSING)));
        }
        var slot = menu.getSlots(target).getFirst();
        if (menu.getCarried().isEmpty()) {
            return new Hint("action.pick_up", around(inInventory(item)), item.getDescription());
        }
        if (slot.getItem().is(item)) {
            return new Hint("action.put_back", around(find(candidate -> isInInventory(candidate)
                    && candidate.getContainerSlot() == inventorySlot)));
        }
        return new Hint(hint, around(Optional.of(slot)));
    }

    private Hint encode() {
        var slot = menu.getSlots(SlotSemantics.BLANK_PATTERN).getFirst();
        if (slot.hasItem()) {
            return new Hint("action.encode", around(screen.encoding().encodeButton()));
        }
        var blank = AEItems.BLANK_PATTERN.asItem();
        return menu.getCarried().is(blank) ? new Hint("action.place_blank", around(Optional.of(slot)))
                : new Hint("action.pick_up", around(inInventory(blank)), blank.getDescription());
    }

    private Rect2i uploadTarget() {
        var button = screen.providers().firstUploadButton();
        return onScreen(button != null ? button : screen.providers().page(), MARGIN);
    }

    private Optional<Slot> find(Predicate<Slot> predicate) {
        return menu.slots.stream().filter(predicate).findFirst();
    }

    private static boolean isInInventory(Slot slot) {
        return slot.container instanceof Inventory;
    }

    private Optional<Slot> inInventory(Item item) {
        return find(slot -> isInInventory(slot) && slot.getItem().is(item));
    }

    private @Nullable Rect2i around(Optional<Slot> slot) {
        return slot.map(found -> onScreen(new Rect(found.x, found.y, 16, 16), MARGIN)).orElse(null);
    }

    private static @Nullable Rect2i around(AbstractWidget widget) {
        return onScreen(List.of(widget), MARGIN);
    }
}
