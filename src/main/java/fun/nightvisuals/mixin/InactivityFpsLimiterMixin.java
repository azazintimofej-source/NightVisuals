package fun.nightvisuals.mixin;

import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.visuals.BlockOverlay;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.InactivityFpsLimiter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InactivityFpsLimiter.class)
public class InactivityFpsLimiterMixin {

    @Shadow
    private int maxFps;

    @Shadow
    private long lastInputTime;

    @Inject(method = "update", at = @At("HEAD"), cancellable = true)
    private void onUpdate(CallbackInfoReturnable<Integer> cir) {
        BlockOverlay blockOverlay = ModuleManager.getModule(BlockOverlay.class);
        if (blockOverlay == null || !blockOverlay.isEnabled()) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null || mc.crosshairTarget == null) return;

        lastInputTime = System.currentTimeMillis();

        cir.setReturnValue(maxFps);
    }
}
