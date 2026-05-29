package fun.nightvisuals.mixin;

import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.render.SwingAnimation;
import fun.nightvisuals.utils.SwingState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.hit.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public abstract class AttackSwingMixin {

    @Inject(method = "handleInputEvents", at = @At("HEAD"))
    private void onAttackStart(CallbackInfo ci) {
        SwingAnimation module = ModuleManager.getModule(SwingAnimation.class);
        if (module == null || !module.isEnabled()) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;

        SwingState.isNonBlockSwing = mc.crosshairTarget == null || mc.crosshairTarget.getType() != HitResult.Type.BLOCK;
    }

    @Inject(method = "handleBlockBreaking", at = @At("HEAD"))
    private void onBlockBreaking(boolean bl, CallbackInfo ci) {
        SwingState.isNonBlockSwing = false;
    }
}