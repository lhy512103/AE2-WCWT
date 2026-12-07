package com.lhy.wcwt.client.gui;

import appeng.client.gui.AESubScreen;
import appeng.client.gui.Icon;
import appeng.client.gui.NumberEntryType;
import appeng.client.gui.widgets.NumberEntryWidget;
import appeng.client.gui.widgets.TabButton;
import appeng.menu.SlotSemantics;
import com.lhy.wcwt.client.WirelessComprehensiveWorkTerminalScreen;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.lhy.wcwt.network.DriveActionPacket;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;

import java.util.ArrayList;
import java.util.function.IntConsumer;

/** AE2's own priority dialog (priority.json) for one drive in the drive panel. */
public class WcwtDrivePrioritySubScreen
        extends AESubScreen<WirelessComprehensiveWorkTerminalMenu, WirelessComprehensiveWorkTerminalScreen> {
    private final NumberEntryWidget priority;
    private final long pos;
    private final IntConsumer onSaved;
    private int lastSent;

    public WcwtDrivePrioritySubScreen(WirelessComprehensiveWorkTerminalScreen parent, long pos, int current,
                                      IntConsumer onSaved) {
        super(parent, "/screens/priority.json");
        this.pos = pos;
        this.onSaved = onSaved;
        this.lastSent = current;

        var icon = getMenu().getHost().getMainMenuIcon();
        widgets.add("back", new TabButton(Icon.ARROW_LEFT, icon.getHoverName(), btn -> {
            save();
            returnToParent();
        }));

        priority = widgets.addNumberEntryWidget("priority", NumberEntryType.UNITLESS);
        priority.setTextFieldStyle(style.getWidget("priorityInput"));
        priority.setMinValue(Integer.MIN_VALUE);
        priority.setMaxValue(Integer.MAX_VALUE);
        priority.setLongValue(current);
        priority.setOnChange(this::save);
        priority.setOnConfirm(() -> {
            save();
            returnToParent();
        });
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

    private void save() {
        priority.getIntValue().ifPresent(value -> {
            if (value != lastSent) {
                lastSent = value;
                com.lhy.wcwt.network.ModNetworking.sendToServer(
                        new DriveActionPacket(DriveActionPacket.Action.PRIORITY, pos, 0, value, null));
                onSaved.accept(value);
            }
        });
    }

    private void removeInjectedSortButtons() {
        var toRemove = new ArrayList<GuiEventListener>();
        for (var child : new ArrayList<>(children())) {
            if (child instanceof Button button) {
                int bx = button.getX() - leftPos;
                int by = button.getY() - topPos;
                boolean inDialog = bx >= 0 && by >= 0 && bx + button.getWidth() <= imageWidth
                        && by + button.getHeight() <= imageHeight;
                // 只移除其他模组注入的整理按钮，保留原版与 AE2 自身的按钮（含数字输入的 +/- 按钮）。
                String pkg = child.getClass().getName();
                boolean aeOwn = pkg.startsWith("appeng.") || pkg.startsWith("net.minecraft.");
                if (inDialog && !aeOwn) {
                    toRemove.add(child);
                }
            }
        }
        toRemove.forEach(this::removeWidget);
    }
}
