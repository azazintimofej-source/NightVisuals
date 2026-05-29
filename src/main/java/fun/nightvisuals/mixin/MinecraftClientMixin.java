package fun.nightvisuals.mixin;

import fun.nightvisuals.config.ConfigManager;
import fun.nightvisuals.event.EventBus;
import fun.nightvisuals.event.impl.EventAction;
import fun.nightvisuals.event.impl.EventTick;
import fun.nightvisuals.gui.HudSettingsOverlay;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.Window;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWImage;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;

@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {
    private static final Logger LOGGER = LoggerFactory.getLogger("NightVisuals-Window");
    private static final String NIGHT_VISUALS_WINDOW_TITLE = "NightVisuals v1.2 - \u041b\u0443\u0447\u0448\u0438\u0439 \u0432\u0438\u0437\u0443\u0430\u043b\u044c\u043d\u044b\u0439 \u043c\u043e\u0434";
    private static final String WINDOW_ICON_RESOURCE = "assets/nightvisuals/textures/window_icon.png";

    private boolean nightVisualsWindowIconApplied;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void onInit(CallbackInfo ci) {
        applyNightVisualsWindowBranding();
    }

    @Inject(method = "updateWindowTitle", at = @At("HEAD"), cancellable = true)
    private void onUpdateWindowTitle(CallbackInfo ci) {
        applyNightVisualsWindowBranding();
        ci.cancel();
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void onTick(CallbackInfo ci) {
        applyNightVisualsWindowBranding();
        EventBus.post(new EventTick());
    }

    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void onOpenScreen(Screen screen, CallbackInfo ci) {
        if (screen == null) {
            EventBus.post(new EventAction(EventAction.Action.CLOSE_CONTAINER));
        } else {
            EventBus.post(new EventAction(EventAction.Action.OPEN_CONTAINER));
        }

        // Блокируем открытие паузы пока активен HudSettingsOverlay
        if (HudSettingsOverlay.isVisible() && screen instanceof net.minecraft.client.gui.screen.GameMenuScreen) {
            HudSettingsOverlay.close();
        }
    }

    @Inject(method = "stop", at = @At("HEAD"))
    private void onStop(CallbackInfo ci) {
        ConfigManager.saveOnShutdown();
    }

    private void applyNightVisualsWindowBranding() {
        MinecraftClient client = (MinecraftClient) (Object) this;
        Window window = client.getWindow();
        if (window == null) {
            return;
        }

        window.setTitle(NIGHT_VISUALS_WINDOW_TITLE);

        if (!nightVisualsWindowIconApplied) {
            nightVisualsWindowIconApplied = tryApplyWindowIcon(window);
        }
    }

    private boolean tryApplyWindowIcon(Window window) {
        byte[] iconBytes;
        try (InputStream stream = MinecraftClientMixin.class.getClassLoader().getResourceAsStream(WINDOW_ICON_RESOURCE)) {
            if (stream == null) {
                LOGGER.warn("Window icon resource not found: {}", WINDOW_ICON_RESOURCE);
                return false;
            }
            iconBytes = stream.readAllBytes();
        } catch (IOException exception) {
            LOGGER.warn("Failed to read window icon resource {}", WINDOW_ICON_RESOURCE, exception);
            return false;
        }

        ByteBuffer sourceBuffer = MemoryUtil.memAlloc(iconBytes.length);
        ByteBuffer imageBuffer = null;
        GLFWImage.Buffer glfwImages = null;

        try {
            sourceBuffer.put(iconBytes).flip();

            IntBuffer width = BufferUtils.createIntBuffer(1);
            IntBuffer height = BufferUtils.createIntBuffer(1);
            IntBuffer channels = BufferUtils.createIntBuffer(1);
            imageBuffer = STBImage.stbi_load_from_memory(sourceBuffer, width, height, channels, 4);
            if (imageBuffer == null) {
                LOGGER.warn("Failed to decode window icon {}: {}", WINDOW_ICON_RESOURCE, STBImage.stbi_failure_reason());
                return false;
            }

            glfwImages = GLFWImage.malloc(1);
            glfwImages.position(0);
            glfwImages.width(width.get(0));
            glfwImages.height(height.get(0));
            glfwImages.pixels(imageBuffer);
            GLFW.glfwSetWindowIcon(window.getHandle(), glfwImages);
            return true;
        } catch (Throwable throwable) {
            LOGGER.warn("Failed to apply NightVisuals window icon", throwable);
            return false;
        } finally {
            if (glfwImages != null) {
                glfwImages.free();
            }
            if (imageBuffer != null) {
                STBImage.stbi_image_free(imageBuffer);
            }
            MemoryUtil.memFree(sourceBuffer);
        }
    }
}
