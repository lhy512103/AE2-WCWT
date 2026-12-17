package com.lhy.wcwt.client.gui.panels;

import com.lhy.wcwt.client.gui.panels.ExtendedPanelLayout.Rect;
import com.lhy.wcwt.compat.CosmeticArmorReworkedBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.stream.IntStream;

/** The slots of Cosmetic Armor Reworked, with a button for each that hides the real armor. */
public final class CosmeticArmorPanel extends ExtendedUIPanel {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_cosmetic_armor.png");
    private static final ResourceLocation ICONS =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_states.png");
    private static final List<String> SLOT_IDS =
            List.of("DECORATIVE_HELMET", "DECORATIVE_ARMOR", "DECORATIVE_SHIN_GUARDS", "DECORATIVE_BOOTS");
    private static final int SLOT_SPACING = 18;
    private static final int TOGGLE_SIZE = 5;

    private final List<Rect> slots;
    private final boolean[] armorHidden = new boolean[SLOT_IDS.size()];
    private long lastUpdate = Long.MIN_VALUE;

    public CosmeticArmorPanel() {
        this(ExtendedPanelLayout.load("wcwt_cosmetic_armor.json"));
    }

    private CosmeticArmorPanel(ExtendedPanelLayout layout) {
        super(TEXTURE, 80, 38, layout.widget("return_button", new Rect(57, -7, 20, 20)));
        slots = IntStream.range(0, SLOT_IDS.size())
                .mapToObj(i -> layout.slot(SLOT_IDS.get(i), new Rect(4 + i * SLOT_SPACING, 16, 0, 0))).toList();
    }

    /** Where the slot is in this panel. The helmet comes first. */
    public Rect slot(int index) {
        return slots.get(index);
    }

    private Rect2i toggleArea(int index) {
        return area(3 + index * SLOT_SPACING, 15, TOGGLE_SIZE, TOGGLE_SIZE);
    }

    /** The other mod counts from the boots. */
    private static int armorSlot(int index) {
        return SLOT_IDS.size() - 1 - index;
    }

    /** Draws the buttons that show or hide the armor. They are in front of the items in the slots. */
    public void renderToggles(GuiGraphics graphics) {
        update();
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(0, 0, 400);
        for (int i = 0; i < slots.size(); i++) {
            var area = toggleArea(i);
            graphics.blit(ICONS, area.getX(), area.getY(), armorHidden[i] ? 208 : 192, 0, TOGGLE_SIZE, TOGGLE_SIZE,
                    256, 256);
        }
        pose.popPose();
    }

    /** Every check is a reflective call, so there is only one per slot and tick. */
    private void update() {
        var minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.player.tickCount == lastUpdate) {
            return;
        }
        lastUpdate = minecraft.player.tickCount;
        for (int i = 0; i < slots.size(); i++) {
            armorHidden[i] = CosmeticArmorReworkedBridge.isSkinArmor(minecraft.player, armorSlot(i));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        var player = Minecraft.getInstance().player;
        if (!isVisible() || button != 0 || player == null || !CosmeticArmorReworkedBridge.isLoaded()) {
            return false;
        }
        for (int i = 0; i < slots.size(); i++) {
            if (toggleArea(i).contains((int) mouseX, (int) mouseY)) {
                CosmeticArmorReworkedBridge.setSkinArmor(player, armorSlot(i),
                        !CosmeticArmorReworkedBridge.isSkinArmor(player, armorSlot(i)));
                lastUpdate = Long.MIN_VALUE;
                playClick();
                return true;
            }
        }
        return false;
    }
}
