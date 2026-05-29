package fun.nightvisuals.mixin;

import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.render.SwingAnimation;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class SwingDurationMixin {

    @Inject(method = "getHandSwingDuration", at = @At("HEAD"), cancellable = true)
    private void overrideSwingDuration(CallbackInfoReturnable<Integer> cir) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.player == null) return;

        if ((Object) this != mc.player) return;

        if (!mc.options.getPerspective().isFirstPerson()) return;

        if (mc.player.getMainHandStack().isEmpty()) return;

        SwingAnimation module = ModuleManager.getModule(SwingAnimation.class);
        if (module == null || !module.isEnabled()) return;

        float speed = SwingAnimation.swingSpeed.getFloat();
        String currentMode = SwingAnimation.mode.getMode();

        int duration;
        if (currentMode.equals("Наклон")) {
            duration = Math.max(1, (int) (18.0f / speed));
        } else {
            duration = Math.max(1, (int) (10.0f / speed));
        }
        cir.setReturnValue(duration);
    }
}