package com.lhy.wcwt.client;

import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.compat.WcwtPolymorphClientCompat;
import com.lhy.wcwt.compat.jei.WcwtJeiBookmarkKeys;
import com.lhy.wcwt.compat.reflect.WcwtReflect;
import com.lhy.wcwt.init.ModMenus;
import appeng.init.client.InitScreens;
import com.lhy.wcwt.network.OpenTerminalHotkeyPacket;
import com.lhy.wcwt.network.OpenToolkitHotkeyPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = WcwtMod.MOD_ID, value = Dist.CLIENT)
public class ModClientSetup {
    private static final boolean DEBUG_TOOLKIT = Boolean.getBoolean("wcwt.debug.toolkit");

    @SubscribeEvent
    public static void onRegisterMenuScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.WCWT_MENU_TYPE, WirelessComprehensiveWorkTerminalScreen::new);
        InitScreens.register(event, ModMenus.WCWT_MAGNET_MENU.get(), WcwtMagnetScreen::new,
                "/screens/wtlib/magnet.json");
        InitScreens.register(event, ModMenus.WCWT_TRASH_MENU.get(), WcwtTrashScreen::new,
                "/screens/wtlib/trash.json");
        WcwtPolymorphClientCompat.registerWidgets();
    }

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(WcwtKeybindings.OPEN_ADVANCED_CODING);
        event.register(WcwtKeybindings.OPEN_COSMETIC_ARMOR);
        event.register(WcwtKeybindings.OPEN_CURIOS);
        event.register(WcwtKeybindings.OPEN_TOOL_SLOTS_BOX);
        event.register(WcwtKeybindings.OPEN_INDEPENDENT_TERMINAL);
        event.register(WcwtKeybindings.OPEN_TOOLKIT);
        event.register(WcwtKeybindings.OPEN_RESONATING_LIGHTNING_PATTERN_CODING);
        event.register(WcwtKeybindings.TOGGLE_FAVORITE_ITEM);
        event.register(WcwtKeybindings.TOOLKIT_BAR_LEFT);
        event.register(WcwtKeybindings.TOOLKIT_BAR_RIGHT);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPracticeMouseButtonPre(InputEvent.MouseButton.Pre event) {
        var minecraft = Minecraft.getInstance();
        var screen = minecraft.screen;
        if (screen == null || event.getButton() != GLFW.GLFW_MOUSE_BUTTON_LEFT || !WcwtPracticeClient.inRoom()) {
            return;
        }

        // Recipe viewers can handle clicks before NeoForge posts the screen events.
        var window = minecraft.getWindow();
        double x = minecraft.mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth();
        double y = minecraft.mouseHandler.ypos() * window.getGuiScaledHeight() / window.getScreenHeight();
        var overlay = WcwtPracticeClient.OVERLAY;
        if (event.getAction() == GLFW.GLFW_PRESS
                ? overlay.press(screen, x, y, event.getButton())
                : overlay.release(screen, x, y, event.getButton())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onScreenMousePressedPre(ScreenEvent.MouseButtonPressed.Pre event) {
        if (event.getScreen() instanceof WirelessComprehensiveWorkTerminalScreen screen
                && screen.handleOnboardingMouseClickPre(event.getMouseX(), event.getMouseY(), event.getButton())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onScreenMouseDraggedPre(ScreenEvent.MouseDragged.Pre event) {
        if (WcwtPracticeClient.inRoom()
                && WcwtPracticeClient.OVERLAY.drag(event.getScreen(), event.getMouseX(), event.getMouseY(), event.getMouseButton())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onScreenMouseScrolledPre(ScreenEvent.MouseScrolled.Pre event) {
        if (event.getScreen() instanceof WirelessComprehensiveWorkTerminalScreen screen
                && screen.handleOnboardingMouseScrollPre(event.getMouseX(), event.getMouseY(), event.getScrollDeltaY())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onScreenRenderPost(ScreenEvent.Render.Post event) {
        if (WcwtPracticeClient.inRoom()) {
            WcwtPracticeClient.OVERLAY.drag(event.getScreen(), event.getMouseX(), event.getMouseY(),
                    GLFW.GLFW_MOUSE_BUTTON_LEFT);
            WcwtPracticeClient.renderOverlay(event.getScreen(), event.getGuiGraphics());
        } else if (event.getScreen() instanceof WirelessComprehensiveWorkTerminalScreen screen) {
            screen.renderOnboardingOverlayPost(event.getGuiGraphics(), event.getMouseX(), event.getMouseY());
        }
    }

    @SubscribeEvent
    public static void onScreenClosing(ScreenEvent.Closing event) {
        WcwtPracticeClient.OVERLAY.clearScreen();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        // The next server only sends restock amounts when a terminal asks for them.
        WcwtRestockState.update(false, java.util.Map.of());
        WcwtFavorites.unload();
        WcwtPracticeClient.clear();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onScreenKeyPressedPre(ScreenEvent.KeyPressed.Pre event) {
        var minecraft = Minecraft.getInstance();
        Screen activeScreen = minecraft.screen;
        WirelessComprehensiveWorkTerminalScreen screen =
                activeScreen instanceof WirelessComprehensiveWorkTerminalScreen wcwtScreen ? wcwtScreen : null;

        if (screen == null) {
            return;
        }
        if (screen.handleOnboardingKeyPressPre(event.getKeyCode(), event.getScanCode(), event.getModifiers())) {
            event.setCanceled(true);
            return;
        }
        if (!screen.isTypingInPatternManagementField() && screen.getFocused() == null
                && !(ModList.get().isLoaded("jei") && WcwtJeiBookmarkKeys.isSearchFieldFocused())
                && screen.handleExtendedUiHotkey(event.getKeyCode(), event.getScanCode())) {
            event.setCanceled(true);
            return;
        }
        if (WcwtKeybindings.TOGGLE_FAVORITE_ITEM.matches(event.getKeyCode(), event.getScanCode())
                && screen.toggleFavoriteForHoveredRepoSlot()) {
            event.setCanceled(true);
            return;
        }
        if (!matchesFillSearchHotkey(event.getKeyCode(), event.getScanCode())) {
            return;
        }
        if (screen.fillProviderSearchFromJeiIngredient()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onClientTickPost(ClientTickEvent.Post event) {
        var minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        if (minecraft.screen instanceof WirelessComprehensiveWorkTerminalScreen) {
            while (WcwtKeybindings.OPEN_INDEPENDENT_TERMINAL.consumeClick()) {
            }
            while (WcwtKeybindings.OPEN_TOOLKIT.consumeClick()) {
                if (DEBUG_TOOLKIT) {
                    WcwtMod.LOGGER.info("WCWT toolkit debug: consumed toolkit hotkey while WCWT screen already open");
                }
            }
            return;
        }
        while (WcwtKeybindings.OPEN_INDEPENDENT_TERMINAL.consumeClick()) {
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(new OpenTerminalHotkeyPacket());
        }
        while (WcwtKeybindings.OPEN_TOOLKIT.consumeClick()) {
            if (DEBUG_TOOLKIT) {
                WcwtMod.LOGGER.info("WCWT toolkit debug: sending OpenToolkitHotkeyPacket, screen={}",
                        minecraft.screen == null ? "<null>" : minecraft.screen.getClass().getName());
            }
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(new OpenToolkitHotkeyPacket());
        }
    }

    private static boolean matchesFillSearchHotkey(int keyCode, int scanCode) {
        var keyMapping = WcwtReflect
                .readStaticField("extendedae_plus", "com.extendedae_plus.client.ModKeybindings", "FILL_SEARCH_KEY")
                .orElse(null);
        if (keyMapping != null) {
            var matched = WcwtReflect.findMethod(keyMapping.getClass(), "matches", int.class, int.class)
                    .flatMap(method -> WcwtReflect.invoke(keyMapping, method, keyCode, scanCode))
                    .filter(Boolean.class::isInstance)
                    .map(Boolean.class::cast);
            if (matched.isPresent()) {
                return matched.get();
            }
        }
        return keyCode == GLFW.GLFW_KEY_F;
    }
}
