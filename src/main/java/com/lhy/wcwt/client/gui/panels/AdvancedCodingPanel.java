package com.lhy.wcwt.client.gui.panels;

import appeng.api.stacks.AEKey;
import com.lhy.wcwt.client.gui.GhostTarget;
import com.lhy.wcwt.client.gui.panels.ExtendedPanelLayout.Rect;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/** Edits finished patterns and the filters of storage cells. */
public final class AdvancedCodingPanel extends ExtendedUIPanel {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_advanced_coding.png");
    private static final Component DIRECTIONS_TITLE =
            Component.translatable("gui.wcwt.advanced_coding.input_direction_title");
    private static final Component CELL_TITLE = Component.translatable("gui.wcwt.advanced_coding.cell_edit_title");

    private final WirelessComprehensiveWorkTerminalMenu menu;
    private final PatternDirections directions;
    private final PatternReplacement replacement;
    private final CellWorkbenchView cell;
    private boolean pressed;

    public AdvancedCodingPanel(WirelessComprehensiveWorkTerminalMenu menu) {
        super(TEXTURE, 134, 186, new Rect(111, -7, 20, 20));
        this.menu = menu;
        var layout = ExtendedPanelLayout.load("wcwt_advanced_coding.json");
        directions = new PatternDirections(this, menu);
        replacement = new PatternReplacement(this, menu, layout);
        cell = new CellWorkbenchView(this, menu, layout);
    }

    /** Where the ingredient and what replaces it are chosen. */
    public Rect2i replacementArea() {
        var first = replacement.replacedArea();
        var second = replacement.replacementArea();
        return new Rect2i(first.getX(), first.getY(), second.getX() + second.getWidth() - first.getX(),
                second.getY() + second.getHeight() - first.getY());
    }

    public List<GhostTarget> ghostTargets(AEKey key) {
        var targets = new ArrayList<>(replacement.ghostTargets());
        targets.addAll(cell.ghostTargets(key));
        return targets;
    }

    @Override
    protected void moved() {
        directions.moved();
        cell.moved();
    }

    @Override
    protected void renderContent(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderText(graphics, DIRECTIONS_TITLE, 4, 3);
        renderText(graphics, CELL_TITLE, 4, 112);
        directions.render(graphics, mouseX, mouseY);
        replacement.render(graphics, mouseX, mouseY);
        cell.render(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderForeground(GuiGraphics graphics) {
        replacement.renderLabels(graphics);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        pressed = isVisible() && (button == 0 || button == 1) && (directions.clicked(mouseX, mouseY, button)
                || replacement.clicked(mouseX, mouseY, button) || cell.clicked(mouseX, mouseY, button))
                || super.mouseClicked(mouseX, mouseY, button);
        return pressed;
    }

    /** Also takes an item that was dragged here from somewhere else. */
    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        directions.released(mouseX, mouseY, button);
        cell.released(mouseX, mouseY, button);
        boolean dropped = !pressed && button == 0 && !menu.getCarried().isEmpty();
        pressed = false;
        return dropped && (replacement.clicked(mouseX, mouseY, button) || cell.setFilterAt(mouseX, mouseY, button));
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return directions.dragged(mouseX, mouseY, button) || cell.dragged(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return cell.scrolled(mouseX, mouseY, scrollY) || directions.scrolled(mouseX, mouseY, scrollY);
    }
}
