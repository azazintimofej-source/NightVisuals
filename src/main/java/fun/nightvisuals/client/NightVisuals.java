package fun.nightvisuals.client;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.binds.BindManager;
import fun.nightvisuals.client.util.CursorManager;
import fun.nightvisuals.commands.CommandRenamerManager;
import fun.nightvisuals.config.ConfigManager;
import fun.nightvisuals.event.impl.EventRender2D;
import fun.nightvisuals.event.impl.EventRender3D;
import fun.nightvisuals.event.impl.EventRenderWorld;
import fun.nightvisuals.friend.FriendManager;
import fun.nightvisuals.gui.AccessoriesScreen;
import fun.nightvisuals.gui.CsGUI;
import fun.nightvisuals.gui.HudSettingsOverlay;
import fun.nightvisuals.hud.HudElement;
import fun.nightvisuals.hud.HudLayoutManager;
import fun.nightvisuals.hud.impl.*;
import fun.nightvisuals.integration.discordrpc.DiscordRPCManager;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.module.utilities.DiscordRPC;
import fun.nightvisuals.notifications.NotificationManager;
import fun.nightvisuals.protection.*;
import fun.nightvisuals.protection.SecurityManager;
import fun.nightvisuals.protection.utils.DefenseMatrix;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.font.UIFont;
import fun.nightvisuals.sounds.ModSounds;
import fun.nightvisuals.utils.S;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.IdentifiedLayer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class NightVisuals implements ClientModInitializer {

    public static NightVisuals instance;
    public static KeyBinding openGuiKey;
    public static KeyBinding openAccessoriesKey;
    public static final boolean DEV_MODE = ProtectionProfile.isDevMode();
    public static final List<HudElement> hudElements = new ArrayList<>();

    private static final Identifier NV_HUD_LAYER = Identifier.of("nightvisuals", "hud_overlay");

    private static final AtomicBoolean authCompleted = new AtomicBoolean(false);
    private static boolean nativeLoaded = false;

    public static int getTextColor() {
        return ClientColor.getTextColor();
    }

    public static HudElement getHudElementAt(double mouseX, double mouseY) {
        for (int i = hudElements.size() - 1; i >= 0; i--) {
            HudElement el = hudElements.get(i);
            if (el.isHovered(mouseX, mouseY)) return el;
        }
        return null;
    }

    public static boolean openHudElementSettings(double mouseX, double mouseY) {
        HudElement el = getHudElementAt(mouseX, mouseY);
        if (el == null) return false;
        Module module = el.getSettingsModule();
        if (module == null) return false;
        return HudSettingsOverlay.open(el, module, mouseX, mouseY);
    }

    @Override
    public void onInitializeClient() {
        instance = this;
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> CursorManager.init());

        try {
            NativeProtection.load();
            nativeLoaded = true;
        } catch (Exception ignored) {
            nativeLoaded = false;
        }

        if (!SecurityManager.validateLoader()) return;

        runProtectionChecks();
        authenticate();

        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                S.get(0), InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, S.get(1)
        ));

        openAccessoriesKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.nightvisuals.accessories", InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_CONTROL, "key.categories.nightvisuals"
        ));

        hudElements.add(new WatermarkElement());
        hudElements.add(new PotionsElement());
        hudElements.add(new ArmorHudElement());
        hudElements.add(new HotKeysElement());
        hudElements.add(new CoordsElement());
        hudElements.add(new InventoryHUDElement());
        hudElements.add(new HotBarElement());
        hudElements.add(new CooldownsHUDElement());
        hudElements.add(new ArrayListElement());
        hudElements.add(new ItemESPElement());
        hudElements.add(new TargetHudElement());

        registerTickEvents();

        HudLayerRegistrationCallback.EVENT.register(layeredDrawer ->
                layeredDrawer.attachLayerAfter(
                        IdentifiedLayer.SUBTITLES,
                        NV_HUD_LAYER,
                        NightVisuals::renderHudLayer
                )
        );

        WorldRenderEvents.LAST.register(context -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null) return;

            UIFont.init();

            MatrixStack ms = context.matrixStack();
            float delta = context.tickCounter().getTickDelta(true);
            boolean fp = mc.options.getPerspective().isFirstPerson();

            EventRender3D e3d = new EventRender3D(ms, delta, context.camera().getPos(), fp);
            EventRenderWorld ew = new EventRenderWorld(ms, delta, context.camera().getPos());

            for (Module m : ModuleManager.modules) {
                if (m.isEnabled()) {
                    m.onEvent(e3d);
                    m.onEvent(ew);
                }
            }
        });

        ScreenEvents.AFTER_INIT.register((client1, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof ChatScreen) {
                ScreenEvents.afterRender(screen).register((screen1, drawContext, mouseX, mouseY, tickDelta) -> {
                    if (HudSettingsOverlay.isVisible() && HudSettingsOverlay.isCloseButtonHovered()) {
                        CursorManager.forceHand();
                    }
                });
            }
        });

        ModSounds.initialize();
        ModuleManager.init();
        ConfigManager.init();
        BindManager.load();
        CommandRenamerManager.load();
        FriendManager.load();
        ConfigManager.registerShutdownHook();
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> CursorManager.destroy());
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> DiscordRPCManager.shutdown());
    }

    private static void renderHudLayer(DrawContext context, RenderTickCounter tickCounter) {
        if (instance == null) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        if (mc.currentScreen != null && !(mc.currentScreen instanceof ChatScreen)) return;

        context.draw();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        instance.renderHudElements(context, tickCounter.getTickDelta(true));
        CursorManager.flushFrame();
        instance.renderNotifications(context);
        context.draw();
    }

    private void runProtectionChecks() {
        if (DEV_MODE || !nativeLoaded) return;
        try {
            if (NativeProtection.verifyDebugger()) {
                AdvancedProtection.nuclearCrash("Debugger detected");
                return;
            }
        } catch (Throwable ignored) {
        }
        try {
            Protection.runAllChecks();
        } catch (Throwable ignored) {
        }
    }

    private void authenticate() {
        if (DEV_MODE) {
            AuthManager.authenticateDev("DevUser", "", "DEV_HWID");
            ConfigFetcher.fetch();
            authCompleted.set(true);
            return;
        }

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (authCompleted.get()) return;

            boolean success = AuthManager.initFromEnv();
            if (!success) {
                AdvancedProtection.nuclearCrash("Auth failed");
            } else {
                SecurityManager.validateLicenseAndConfig();
            }
            authCompleted.set(true);
        });
    }

    private void registerTickEvents() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            DiscordRPC rpcModule = ModuleManager.getModule(fun.nightvisuals.module.utilities.DiscordRPC.class);
            if (rpcModule != null && rpcModule.isEnabled()) {
                DiscordRPCManager.tick();
            }
            if (client.player == null) return;

            for (Module m : ModuleManager.modules) {
                if (m.isEnabled()) m.onTick();
            }

            while (openGuiKey.wasPressed()) {
                client.setScreen(new CsGUI());
            }

            while (openAccessoriesKey.wasPressed()) {
                client.setScreen(new AccessoriesScreen());
            }

            if (client.currentScreen != null) return;

            for (Module m : ModuleManager.modules) {
                int key = m.getKey();
                if (key == 0 || key == GLFW.GLFW_KEY_UNKNOWN) continue;

                if (InputUtil.isKeyPressed(client.getWindow().getHandle(), key)) {
                    if (!m.isKeyHolding()) {
                        m.toggle();
                        ConfigManager.requestAutoSave();
                        NotificationManager.show(m.getName(),
                                m.isEnabled() ? S.get(2) : S.get(3),
                                NotificationManager.Type.BIND);
                        m.setKeyHolding(true);
                    }
                } else {
                    m.setKeyHolding(false);
                }
            }

            for (int key = 32; key <= 348; key++) {
                if (InputUtil.isKeyPressed(client.getWindow().getHandle(), key)) {
                    BindManager.onKey(key);
                } else {
                    BindManager.onKeyRelease(key);
                }
            }
        });
    }

    public static void renderHudInScreen(DrawContext dc, float tickDelta) {
        if (instance == null) return;
        try {
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
        } catch (Throwable ignored) {
        }
        instance.renderHudElements(dc, tickDelta);
        instance.renderNotifications(dc);
        dc.draw();
    }

    private void renderNotifications(DrawContext dc) {
        if (MinecraftClient.getInstance().currentScreen == null) {
            NotificationManager.render(dc);
        }
    }

    private void renderHudElements(DrawContext dc, float tickDelta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;

        MatrixStack matrices = dc.getMatrices();

        dc.draw();
        matrices.push();
        RenderSystem.disableDepthTest();

        boolean faultScaled = false;
        try {
            if (!DEV_MODE && DefenseMatrix.isFaulted()) {
                matrices.push();
                matrices.scale(0.0001f, 0.0001f, 0.0001f);
                faultScaled = true;
            }

            UIFont.init();
            if (UIFont.fontSmall == null) return;

            EventRender2D render2D = new EventRender2D(
                dc,
                tickDelta,
                mc.getWindow().getScaledWidth(),
                mc.getWindow().getScaledHeight()
        );

            for (Module m : ModuleManager.modules) {
                if (m.isEnabled()) {
                    m.onEvent(render2D);
                }
            }

            double mouseX = mc.mouse.getX() * mc.getWindow().getScaledWidth() / mc.getWindow().getWidth();
            double mouseY = mc.mouse.getY() * mc.getWindow().getScaledHeight() / mc.getWindow().getHeight();

            HudLayoutManager.updateForScreenChange(hudElements);

            boolean hudHovered = false;

            Render.setCurrentDrawContext(dc);

            try {
                boolean hudInteractionAllowed = mc.currentScreen instanceof ChatScreen;

                try {
                    RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
                    RenderSystem.enableBlend();
                    RenderSystem.defaultBlendFunc();
                    RenderSystem.disableDepthTest();
                } catch (Throwable ignored) {
                }

                for (HudElement el : hudElements) {

                    if (hudInteractionAllowed) {
                        el.updateDragging((int) mouseX, (int) mouseY);
                    }

                    if (!hudHovered && hudInteractionAllowed && el.isHovered(mouseX, mouseY) && el.isDraggable()) {
                        hudHovered = true;
                    }

                    try {
                        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
                        RenderSystem.enableBlend();
                        RenderSystem.defaultBlendFunc();
                        RenderSystem.disableDepthTest();
                    } catch (Throwable ignored) {
                    }

                    el.render(dc);
                    dc.draw();
                }
            } finally {
                Render.clearCurrentDrawContext();
            }
        } finally {
            if (faultScaled) {
                matrices.pop();
            }
            matrices.pop();
            RenderSystem.enableDepthTest();
        }
    }
}