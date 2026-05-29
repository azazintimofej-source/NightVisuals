package fun.nightvisuals.mixin;

import fun.nightvisuals.gui.CsGUI;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public class MouseMixin {

    @Inject(method = "onMouseButton", at = @At("HEAD"))
    private void onMouseButton(long window, int button, int action, int mods, CallbackInfo ci) {
        if (action != 1) return;
        if (button == 0) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        if (!(mc.currentScreen instanceof CsGUI)) return;

        CsGUI gui = (CsGUI) mc.currentScreen;
        double mx = mc.mouse.getX() * (double) mc.getWindow().getScaledWidth() / (double) mc.getWindow().getWidth();
        double my = mc.mouse.getY() * (double) mc.getWindow().getScaledHeight() / (double) mc.getWindow().getHeight();

        gui.mouseClicked(mx, my, button);
    }
}