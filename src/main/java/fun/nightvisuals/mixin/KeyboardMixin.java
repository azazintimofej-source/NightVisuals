package fun.nightvisuals.mixin;

import fun.nightvisuals.event.EventBus;
import fun.nightvisuals.event.impl.EventKey;
import fun.nightvisuals.gui.HudSettingsOverlay;
import net.minecraft.client.Keyboard;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Keyboard.class)
public class KeyboardMixin {

    @Inject(method = "onKey", at = @At("HEAD"), cancellable = true)
    private void onKey(long window, int key, int scancode, int action, int mods, CallbackInfo ci) {
        if (HudSettingsOverlay.isVisible()) {
            if (action == GLFW.GLFW_PRESS || action == GLFW.GLFW_REPEAT) {
                HudSettingsOverlay.keyPressed(key, mods);
            } else if (action == GLFW.GLFW_RELEASE) {
                HudSettingsOverlay.keyReleased(key);
            }
            ci.cancel();
            return;
        }

        if (window == MinecraftClient.getInstance().getWindow().getHandle()
                && MinecraftClient.getInstance().currentScreen == null
                && action == GLFW.GLFW_PRESS) {
            EventBus.post(new EventKey(key));
        }
    }
}