package com.lhy.wcwt.client;

import appeng.api.stacks.GenericStack;
import appeng.client.gui.AESubScreen;
import appeng.client.gui.Icon;
import appeng.client.gui.NumberEntryType;
import appeng.client.gui.me.common.ClientDisplaySlot;
import appeng.client.gui.widgets.AE2Button;
import appeng.client.gui.widgets.NumberEntryWidget;
import appeng.client.gui.widgets.TabButton;
import appeng.menu.SlotSemantics;
import com.google.common.primitives.Longs;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;
import org.anti_ad.mc.ipn.api.IPNIgnore;

import java.util.ArrayList;
import java.util.function.Consumer;

/** Asks for the amount of one ingredient or product of a processing pattern. */
@IPNIgnore
final class PatternAmountSubScreen
        extends AESubScreen<WirelessComprehensiveWorkTerminalMenu, WirelessComprehensiveWorkTerminalScreen> {
    private final NumberEntryWidget amount;
    private final GenericStack currentStack;
    private final Consumer<GenericStack> setter;

    PatternAmountSubScreen(WirelessComprehensiveWorkTerminalScreen parent,
                           GenericStack currentStack,
                           Consumer<GenericStack> setter) {
        super(parent, "/screens/set_processing_pattern_amount.json");
        this.currentStack = currentStack;
        this.setter = setter;

        widgets.addButton("save", Component.translatable("gui.ae2.Set"), btn -> confirm());
        var icon = getMenu().getHost().getMainMenuIcon();
        widgets.add("back", new TabButton(Icon.BACK, icon.getHoverName(), btn -> returnToParent()));

        this.amount = widgets.addNumberEntryWidget("amountToStock", NumberEntryType.of(currentStack.what()));
        this.amount.setLongValue(currentStack.amount());
        this.amount.setMaxValue(getMaxAmount());
        this.amount.setTextFieldStyle(style.getWidget("amountToStockInput"));
        this.amount.setMinValue(0);
        this.amount.setHideValidationIcon(true);
        this.amount.setOnConfirm(this::confirm);

        addClientSideSlot(new ClientDisplaySlot(currentStack), SlotSemantics.MACHINE_OUTPUT);
    }

    @Override
    protected void init() {
        super.init();
        setSlotsHidden(SlotSemantics.TOOLBOX, true);
        removeInjectedSortButtons();
    }

    @Override
    protected void updateBeforeRender() {
        super.updateBeforeRender();
        removeInjectedSortButtons();
    }

    private void removeInjectedSortButtons() {
        var toRemove = new ArrayList<GuiEventListener>();
        for (var child : new ArrayList<>(children())) {
            if (child instanceof Button button) {
                int x = button.getX() - leftPos;
                int y = button.getY() - topPos;
                boolean inDialog = x >= 0 && y >= 0 && x + button.getWidth() <= imageWidth && y + button.getHeight() <= imageHeight;
                boolean isAeOwnButton = child instanceof TabButton
                        || child instanceof AE2Button;
                if (inDialog && !isAeOwnButton) {
                    toRemove.add(child);
                }
            }
        }
        toRemove.forEach(this::removeWidget);
    }

    private void confirm() {
        this.amount.getLongValue().ifPresent(newAmount -> {
            newAmount = Longs.constrainToRange(newAmount, 0, getMaxAmount());
            if (newAmount <= 0) {
                setter.accept(null);
            } else {
                setter.accept(new GenericStack(currentStack.what(), newAmount));
            }
            returnToParent();
        });
    }

    private long getMaxAmount() {
        return 999999L * (long) currentStack.what().getAmountPerUnit();
    }
}
