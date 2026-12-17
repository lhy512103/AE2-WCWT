package com.lhy.wcwt.client.gui.panels;

import appeng.client.gui.Icon;
import com.lhy.wcwt.client.gui.panels.ExtendedPanelLayout.Rect;
import com.lhy.wcwt.client.gui.widgets.IconButton;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.lhy.wcwt.network.ResonatingLightningPatternActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Makes overload patterns of AE2 Lightning Tech and resonating patterns of AE2 Crystal Science. */
public final class ResonatingLightningPatternCodingPanel extends ExtendedUIPanel {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("ae2",
            "textures/guis/wcwt/wcwt_resonating_lightning_pattern_coding.png");
    private static final boolean HAS_LIGHTNING_TECH = ModList.get().isLoaded("ae2lt");
    private static final boolean HAS_CRYSTAL_SCIENCE = ModList.get().isLoaded("ae2cs");
    private static final Component OVERLOAD_TITLE = Component.translatable("gui.wcwt_rlpattern_coding.lightningtitle");
    private static final Component RESONATING_TITLE =
            Component.translatable("gui.wcwt_rlpattern_coding.resonatingtitle");
    private static final String STORAGE = "resonating_storage";

    private final ExtendedPanelLayout layout;
    private final @Nullable OverloadModeList overloadModes;

    public ResonatingLightningPatternCodingPanel(WirelessComprehensiveWorkTerminalMenu menu) {
        this(menu, ExtendedPanelLayout.load("wcwt_resonating_lightning_pattern_coding.json"));
    }

    private ResonatingLightningPatternCodingPanel(WirelessComprehensiveWorkTerminalMenu menu,
                                                  ExtendedPanelLayout layout) {
        super(TEXTURE, 134, 186, layout.widget("return_button", new Rect(111, -8, 20, 20)));
        this.layout = layout;
        overloadModes = HAS_LIGHTNING_TECH ? new OverloadModeList(this, menu, layout) : null;
        if (HAS_CRYSTAL_SCIENCE) {
            var position = layout.widget("resonating_convert", new Rect(56, 98, 16, 16));
            addChild(IconButton.onToolbarButton(16, () -> Icon.SCHEDULING_RANDOM,
                    Component.translatable("gui.wcwt.rlpc.resonating_convert"),
                    () -> PacketDistributor.sendToServer(new ResonatingLightningPatternActionPacket(
                            ResonatingLightningPatternActionPacket.Action.CONVERT_TO_RESONATING, new int[0],
                            new int[0]))), position.left(), position.top());
        }
    }

    // Where the slots for resonating patterns are in this panel

    public Rect firstStorageSlot() {
        return layout.slot(STORAGE, new Rect(4, 124, 0, 0));
    }

    public int storageColumns() {
        return layout.slotColumns(STORAGE, 7);
    }

    public int storageSpacingX() {
        return layout.slotInt(STORAGE, "slotSpacingX", 16);
    }

    public int storageSpacingY() {
        return layout.slotInt(STORAGE, "slotSpacingY", 16);
    }

    @Override
    protected void renderContent(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (overloadModes != null) {
            renderText(graphics, OVERLOAD_TITLE, 3, 3);
            overloadModes.render(graphics, mouseX, mouseY);
        }
        if (HAS_CRYSTAL_SCIENCE) {
            renderText(graphics, RESONATING_TITLE, 3, 95);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return isVisible() && overloadModes != null && button == 0 && overloadModes.clicked(mouseX, mouseY)
                || super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (overloadModes != null) {
            overloadModes.released();
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return overloadModes != null && overloadModes.dragged(mouseY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (overloadModes == null || !getBounds().contains((int) mouseX, (int) mouseY)) {
            return false;
        }
        overloadModes.scrolled(scrollY);
        return true;
    }
}
