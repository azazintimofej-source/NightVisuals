package fun.nightvisuals.mixin;

import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.visuals.KillEffect;
import fun.nightvisuals.render.core.MixinRenderContext;
import fun.nightvisuals.render.effects.killeffects.KillEffectState;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class EntityCaptureMixin {

    @Inject(
            method = "updateRenderState(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL")
    )
    private void captureEntityAndFixState(LivingEntity entity, LivingEntityRenderState state, float tickDelta, CallbackInfo ci) {
        MixinRenderContext.setEntity(entity);

        if (!entity.isDead() && entity.getHealth() > 0) {
            if (KillEffectState.hasAnyState(entity.getId())) {
                KillEffectState.clearIfAlive(entity.getId());
            }
            return;
        }

        KillEffect killEffect = ModuleManager.getModule(KillEffect.class);
        if (killEffect == null || !killEffect.isEnabled()) return;

        if (!KillEffect.mode.getMode().equalsIgnoreCase("Растворение")) return;

        KillEffectState.DissolveState dissolveState = KillEffectState.getDissolveState(entity.getId());
        if (dissolveState == null) return;

        float progress = dissolveState.getProgress();
        if (progress < 1.0f) {
            state.deathTime = 0.0f;
            state.flipUpsideDown = false;
            state.shaking = false;
            state.baby = entity.isBaby();
            state.invisible = false;
        }
    }
}