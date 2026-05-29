package fun.nightvisuals.mixin;

import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.visuals.KillEffect;
import fun.nightvisuals.render.core.MixinRenderContext;
import fun.nightvisuals.render.effects.killeffects.KillEffectState;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static fun.nightvisuals.render.effects.killeffects.KillEffectMode.*;

@Mixin(LivingEntityRenderer.class)
public abstract class KillEffectMixin<S extends LivingEntityRenderState, M extends EntityModel<? super S>> {

    @Unique
    private static final ThreadLocal<Boolean> DISSOLVE_PUSHED = ThreadLocal.withInitial(() -> false);

    @Unique
    private static float smootherStep(float t) {
        t = MathHelper.clamp(t, 0f, 1f);
        return t * t * t * (t * (t * 6f - 15f) + 10f);
    }

    @Inject(
            method = "render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void onRenderHead(S state, MatrixStack matrices, VertexConsumerProvider provider, int light, CallbackInfo ci) {
        DISSOLVE_PUSHED.set(false);

        LivingEntity entity = MixinRenderContext.getEntity();
        if (entity == null) return;

        int entityId = entity.getId();

        if (KillEffectState.isDissolveCompleted(entityId)) {
            ci.cancel();
            return;
        }

        KillEffect killEffect = ModuleManager.getModule(KillEffect.class);
        if (killEffect == null || !killEffect.isEnabled()) return;

        KillEffectState.DissolveState dissolve = KillEffectState.getDissolveState(entityId);
        if (dissolve == null) {
            if (KillEffectState.wasProcessed(entityId)) {
                KillEffectState.markDissolveCompleted(entityId);
                ci.cancel();
            }
            return;
        }

        if (DISSOLVE.equals(dissolve.getDissolveMode())) {
            ci.cancel();
            return;
        }

        if (dissolve.getProgress() >= 1.0f) {
            KillEffectState.markDissolveCompleted(entityId);
            ci.cancel();
            return;
        }

        String mode = dissolve.getDissolveMode();
        float h = entity.getHeight();

        matrices.push();
        DISSOLVE_PUSHED.set(true);

        if (SOUL.equals(mode)) {
            float p = smootherStep(dissolve.getProgress());
            float targetY = KillEffect.soulHoleHeight.getValue() - h * 0.5f;

            matrices.translate(0, p * targetY, 0);
            matrices.translate(0, h * 0.5, 0);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(p * 540f));

            float scale = p < 0.3f ? 1f : 1f - smootherStep((p - 0.3f) / 0.7f);
            scale = Math.max(0.01f, scale);
            matrices.scale(scale, scale, scale);
            matrices.translate(0, -h * 0.5, 0);
        } else if (BURST.equals(mode)) {
            float inflate = 1f + smootherStep(dissolve.getProgress()) * 0.25f;
            matrices.translate(0, h * 0.5, 0);
            matrices.scale(inflate, inflate, inflate);
            matrices.translate(0, -h * 0.5, 0);
        }
    }

    @Inject(
            method = "setupTransforms(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;FF)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void killDeathRotation(S state, MatrixStack matrices, float bodyYaw, float baseHeight, CallbackInfo ci) {
        LivingEntity entity = MixinRenderContext.getEntity();
        if (entity == null) return;

        KillEffect killEffect = ModuleManager.getModule(KillEffect.class);
        if (killEffect == null || !killEffect.isEnabled()) return;

        KillEffectState.DissolveState dissolve = KillEffectState.getDissolveState(entity.getId());
        if (dissolve != null && dissolve.getProgress() < 1.0f) {
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180f - bodyYaw));
            ci.cancel();
        }
    }

    @Inject(
            method = "render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("TAIL")
    )
    private void onRenderTail(S state, MatrixStack matrices, VertexConsumerProvider provider, int light, CallbackInfo ci) {
        if (DISSOLVE_PUSHED.get()) {
            matrices.pop();
            DISSOLVE_PUSHED.set(false);
        }
    }
}