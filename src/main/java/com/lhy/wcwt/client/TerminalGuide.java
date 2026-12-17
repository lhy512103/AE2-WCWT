package com.lhy.wcwt.client;

import com.lhy.wcwt.api.IExtendedUIHost.ExtendedUIType;
import com.lhy.wcwt.client.ProviderToolbar.Button;
import com.lhy.wcwt.client.gui.WcwtOnboardingOverlay;
import com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.GuideTopic;
import com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.Step;
import com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea;
import com.lhy.wcwt.client.gui.WcwtPracticeGuideScreen;
import com.lhy.wcwt.client.gui.panels.ExtendedPanelLayout.Rect;
import com.lhy.wcwt.config.WcwtClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** The guide that explains the terminal step by step, and every panel when it is opened for the first time. */
final class TerminalGuide extends TerminalSection implements WcwtOnboardingOverlay.Host {
    private final WcwtOnboardingOverlay overlay = new WcwtOnboardingOverlay(this);
    private final AbstractWidget button;
    /** How the terminal was when the guide started, which collapses and expands it. */
    private @Nullable Boolean collapsedBefore;
    /** What was in the text fields that some steps fill in. */
    private @Nullable Texts textsBefore;

    private record Texts(String search, String mapping) {
    }

    /** @param button the button that opens the guide, which the guide mentions at its end */
    TerminalGuide(WirelessComprehensiveWorkTerminalScreen screen, AbstractWidget button) {
        super(screen);
        this.button = button;
    }

    void copyFrom(TerminalGuide previous) {
        collapsedBefore = previous.collapsedBefore;
        textsBefore = previous.textsBefore;
        overlay.restoreSnapshot(previous.overlay.captureSnapshot());
    }

    /** Offers the practice room and this guide. */
    void openMenu() {
        WcwtClientConfig.markGuideTopicSeen("practice_intro");
        Minecraft.getInstance().setScreen(new WcwtPracticeGuideScreen(screen, () -> {
            if (collapsedBefore == null) {
                collapsedBefore = screen.isCollapsed();
            }
            overlay.openTopic(GuideTopic.MAIN, true);
        }));
    }

    void panelOpened(ExtendedUIType type) {
        if (WcwtPracticeClient.inRoom() || overlay.isActive()) {
            return;
        }
        var topic = switch (type) {
            case ADVANCED_CODING -> GuideTopic.ADVANCED_CODING;
            case DRIVE -> GuideTopic.DRIVE;
            case TOOLKIT -> GuideTopic.TOOLKIT;
            case CURIOS -> GuideTopic.CURIOS;
            case COSMETIC_ARMOR -> GuideTopic.COSMETIC_ARMOR;
            case TOOL_SLOTS_BOX -> GuideTopic.TOOLBOX;
            case RESONATING_LIGHTNING_PATTERN_CODING -> GuideTopic.RESONATING_LIGHTNING;
            case NONE -> null;
        };
        if (topic != null && !WcwtClientConfig.hasSeenGuideTopic(topic.id())) {
            overlay.openTopic(topic, false);
        }
    }

    boolean isActive() {
        return overlay.isActive();
    }

    boolean clicked(double mouseX, double mouseY, int button) {
        return overlay.mouseClicked(mouseX, mouseY, button);
    }

    boolean scrolled(double mouseX, double mouseY, double wheel) {
        return overlay.mouseScrolled(mouseX, mouseY, wheel);
    }

    boolean keyPressed(int key, int scanCode, int modifiers) {
        return overlay.keyPressed(key, scanCode, modifiers);
    }

    void render(GuiGraphics graphics, int mouseX, int mouseY) {
        overlay.render(graphics, font(), screen.width, screen.height, mouseX, mouseY);
    }

    // What the steps change in the terminal

    @Override
    public void onStepEnter(GuideTopic topic, Step step) {
        if (topic == GuideTopic.MAIN) {
            switch (step) {
                case COLLAPSE_EXPANDED_DEMO, BATCH_PROCESSING, PATTERN_CACHE -> {
                    if (screen.isCollapsed()) {
                        screen.setCollapsed(false);
                        return;
                    }
                }
                case COLLAPSE_RETURN_DEMO -> {
                    if (!screen.isCollapsed()) {
                        screen.setCollapsed(true);
                        return;
                    }
                }
                default -> {
                }
            }
        }
        var recipe = Component.translatable("gui.wcwt.guide.demo.map_raw").getString();
        var machine = Component.translatable("gui.wcwt.guide.demo.map_target").getString();
        switch (step) {
            case EAEP_MAP_DEMO_1 -> fillIn(new Texts(recipe, ""));
            case EAEP_MAP_DEMO_2 -> fillIn(new Texts(recipe, machine));
            case EAEP_MAP_DEMO_3 -> fillIn(new Texts(machine, ""));
            case EAEP_MAP_DEMO_4 -> fillIn(new Texts(machine, machine));
            default -> restoreTexts();
        }
    }

    @Override
    public void onGuideClose(GuideTopic topic) {
        restoreTexts();
        WcwtClientConfig.markGuideTopicSeen(topic.id());
        var before = collapsedBefore;
        collapsedBefore = null;
        if (topic == GuideTopic.MAIN && before != null && before != screen.isCollapsed()) {
            screen.setCollapsed(before);
        }
    }

    /** Fills in the text fields for a moment. Nothing of it is saved. */
    private void fillIn(Texts texts) {
        var toolbar = screen.providers().toolbar();
        if (textsBefore == null) {
            textsBefore = new Texts(toolbar.searchText(), toolbar.mappingText());
        }
        toolbar.setSearchText(texts.search());
        toolbar.setMappingText(texts.mapping());
    }

    private void restoreTexts() {
        if (textsBefore != null) {
            var before = textsBefore;
            fillIn(before);
            textsBefore = null;
        }
    }

    // Where the steps are

    @Override
    public TargetArea locate(Step step) {
        var demo = switch (step) {
            case BATCH_PROCESSING -> "batch";
            case MANUAL_BULK_CRAFT -> "bulk_craft";
            case PATTERN_MULTIPLIERS -> "multiplier";
            case MGMT_DISPLAY_AND_COMPACT -> "compact_slots";
            case EAEP_PROCESSING_UNIQUE -> "unique_upload";
            case EAEP_MAP_DEMO_1 -> "map1";
            case EAEP_MAP_DEMO_2 -> "map2";
            case EAEP_MAP_DEMO_3 -> "map3";
            case EAEP_MAP_DEMO_4 -> "map4";
            case ADV_DIRECTION_EDITOR -> "directions";
            case DRIVE_WORKBENCH_DRAWER -> "drive_workbench";
            default -> null;
        };
        return new TargetArea(areaOf(step), demo == null ? null : Component.translatable("gui.wcwt.guide.demo." + demo));
    }

    private @Nullable Rect2i areaOf(Step step) {
        int width = screen.getXSize();
        int height = screen.getYSize();
        var toolbar = screen.providers().toolbar();
        return switch (step) {
            case COLLAPSE_INTRO, COLLAPSE_RETURN_DEMO -> around(screen.panels().collapseButton());
            case COLLAPSE_EXPANDED_DEMO -> onlyExpanded(new Rect(5, height - 155, 346, 56));
            case BATCH_PROCESSING -> onlyExpanded(new Rect(5, height - 155, 168, 56));
            case PATTERN_CACHE -> onlyExpanded(new Rect(173, height - 155, 178, 56));
            case TOP_FILTERS -> onScreen(new Rect(76, 1, 260, 17), 0);
            case FAVORITES_AND_VIEWCELLS -> onScreen(new Rect(-18, 2, 22, Math.min(130, height - 20)), 0);
            case MANUAL_MODES -> onScreen(screen.workspace().modeButtons(), 3);
            case MANUAL_WORKBENCH_SUBS -> orElse(onScreen(screen.workspace().optionButtons(), 3), workspaceArea());
            case MANUAL_BULK_CRAFT -> workspaceArea();
            case PATTERN_ENCODE_TOOLS -> orElse(onScreen(screen.encoding().optionButtons(), 3), encodingArea());
            case PATTERN_MULTIPLIERS -> encodingArea();
            case PATTERN_ENCODE_BTN -> around(screen.encoding().encodeButton());
            case MGMT_DISPLAY_AND_COMPACT -> around(Button.DISPLAY_MODE, Button.SHOW_SLOTS);
            case MGMT_AUTO_UPLOAD_CRAFTING -> around(Button.AUTO_UPLOAD);
            case MGMT_SEARCH_AND_PROVIDERS -> {
                var page = screen.providers().page();
                yield onScreen(new Rect(page.left(), page.top(), page.width() + 14, page.height()), 2);
            }
            case EAEP_PROCESSING_UNIQUE -> {
                var page = screen.providers().page();
                int top = toolbar.searchRect().top() - 2;
                yield onScreen(new Rect(173, top, 180, Math.max(48, page.top() + page.height() + 2 - top)), 0);
            }
            case EAEP_MAP_DEMO_1 -> onScreen(toolbar.searchRect(), 2);
            case EAEP_MAP_DEMO_2 -> onScreen(toolbar.mappingRect(), 2);
            case EAEP_MAP_DEMO_3 -> around(Button.ADD_MAPPING);
            case EAEP_MAP_DEMO_4 -> around(Button.DELETE_MAPPING, Button.CANCEL);
            case REOPEN_GUIDE_AND_EXTENSIONS -> around(button);

            case ADV_DIRECTION_EDITOR, ADV_CELL_CONFIG -> screen.panels().areaOf(ExtendedUIType.ADVANCED_CODING);
            case ADV_BATCH_REPLACE -> {
                var panel = screen.panels().advancedCoding();
                yield panel.isVisible() ? grow(panel.replacementArea(), 3)
                        : screen.panels().areaOf(ExtendedUIType.ADVANCED_CODING);
            }
            case DRIVE_HEADER_PRIORITY, DRIVE_CELL_SHIFT, DRIVE_WORKBENCH_DRAWER ->
                    screen.panels().areaOf(ExtendedUIType.DRIVE);
            case TOOLKIT_STORAGE, TOOLKIT_HOTBAR ->
                    orElse(screen.toolkit().bounds(), screen.panels().areaOf(ExtendedUIType.TOOLKIT));
            case CURIOS_OVERVIEW -> screen.panels().areaOf(ExtendedUIType.CURIOS);
            case COSMETIC_ARMOR_OVERVIEW -> screen.panels().areaOf(ExtendedUIType.COSMETIC_ARMOR);
            case TOOLBOX_OVERVIEW -> screen.panels().areaOf(ExtendedUIType.TOOL_SLOTS_BOX);
            case RESONATING_LIGHTNING_OVERVIEW ->
                    screen.panels().areaOf(ExtendedUIType.RESONATING_LIGHTNING_PATTERN_CODING);
        };
    }

    private static Rect2i orElse(@Nullable Rect2i area, Rect2i fallback) {
        return area != null ? area : fallback;
    }

    private @Nullable Rect2i onlyExpanded(Rect area) {
        return screen.isCollapsed() ? around(screen.panels().collapseButton()) : onScreen(area, 0);
    }

    private Rect2i workspaceArea() {
        boolean collapsed = screen.isCollapsed();
        return onScreen(new Rect(5, screen.getYSize() - (collapsed ? 191 : 235), 166, collapsed ? 88 : 80), 0);
    }

    private Rect2i encodingArea() {
        return onScreen(new Rect(173, screen.getYSize() - (screen.isCollapsed() ? 191 : 235), 178, 80), 0);
    }

    private static @Nullable Rect2i around(AbstractWidget widget) {
        return onScreen(List.of(widget), 3);
    }

    private @Nullable Rect2i around(Button... buttons) {
        Rect2i area = null;
        for (var button : buttons) {
            var rect = screen.providers().toolbar().rect(button);
            if (rect != null) {
                var next = onScreen(rect, 2);
                area = area == null ? next : union(area, next);
            }
        }
        return area;
    }

    private static Rect2i union(Rect2i a, Rect2i b) {
        int left = Math.min(a.getX(), b.getX());
        int top = Math.min(a.getY(), b.getY());
        int right = Math.max(a.getX() + a.getWidth(), b.getX() + b.getWidth());
        int bottom = Math.max(a.getY() + a.getHeight(), b.getY() + b.getHeight());
        return new Rect2i(left, top, right - left, bottom - top);
    }

    private static Rect2i grow(Rect2i area, int margin) {
        return new Rect2i(area.getX() - margin, area.getY() - margin, area.getWidth() + 2 * margin,
                area.getHeight() + 2 * margin);
    }
}
