package fun.nightvisuals.mixin;

import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.visuals.KillEffect;
import fun.nightvisuals.render.core.MixinRenderContext;
import fun.nightvisuals.render.effects.killeffects.KillEffectState;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.entity.state.ArmedEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemFeatureRenderer.class)
public abstract class HeldItemFeatureRendererMixin {

    @Inject(
            method = "render(Lnet/minecraft/client/util/math/MatrixStack;"
                    + "Lnet/minecraft/client/render/VertexConsumerProvider;I"
                    + "Lnet/minecraft/client/render/entity/state/ArmedEntityRenderState;FF)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void onRender(MatrixStack matrices, VertexConsumerProvider provider,
                          int light, ArmedEntityRenderState state,
                          float limbAngle, float limbDistance,
                          CallbackInfo ci) {
        KillEffect killEffect = ModuleManager.getModule(KillEffect.class);
        if (killEffect == null || !killEffect.isEnabled()) return;

        LivingEntity entity = MixinRenderContext.getEntity();
        if (entity == null) return;

        KillEffectState.DissolveState dissolve = KillEffectState.getDissolveState(entity.getId());
        if (dissolve != null && dissolve.getProgress() < 1.0f) {
            ci.cancel();
        }
    }
}