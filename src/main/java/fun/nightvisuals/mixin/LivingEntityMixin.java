package fun.nightvisuals.mixin;

import fun.nightvisuals.module.utilities.Optimization;
import fun.nightvisuals.render.effects.killeffects.KillEffectState;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @ModifyConstant(method = "updatePostDeath", constant = @Constant(intValue = 20))
    private int extendDeathAnimationWindow(int vanillaTicks) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (!entity.getWorld().isClient()) return vanillaTicks;

        KillEffectState.DissolveState dissolve = KillEffectState.getDissolveState(entity.getId());
        if (dissolve == null) return vanillaTicks;

        int dissolveTicks = (int) Math.ceil(dissolve.getDurationMs() / 50.0);
        return Math.max(vanillaTicks, dissolveTicks + 2);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void freezeOnDissolve(CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (!entity.getWorld().isClient()) return;

        KillEffectState.DissolveState dissolve = KillEffectState.getDissolveState(entity.getId());
        if (dissolve == null) return;

        double[] deathPos = KillEffectState.getDeathPosition(entity.getId());
        if (deathPos != null) {
            entity.setVelocity(0, 0, 0);
            entity.setPosition(deathPos[0], deathPos[1], deathPos[2]);
            entity.prevX = deathPos[0];
            entity.prevY = deathPos[1];
            entity.prevZ = deathPos[2];
            entity.lastRenderX = deathPos[0];
            entity.lastRenderY = deathPos[1];
            entity.lastRenderZ = deathPos[2];
        }
    }

    @Inject(method = "tickMovement", at = @At("HEAD"), cancellable = true)
    private void cancelMovementOnDissolve(CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (!entity.getWorld().isClient()) return;

        KillEffectState.DissolveState dissolve = KillEffectState.getDissolveState(entity.getId());
        if (dissolve != null) {
            double[] deathPos = KillEffectState.getDeathPosition(entity.getId());
            if (deathPos != null) {
                entity.setVelocity(0, 0, 0);
                entity.setPosition(deathPos[0], deathPos[1], deathPos[2]);
            }
            ci.cancel();
        }
    }

    @Inject(method = "fall", at = @At("HEAD"), cancellable = true)
    private void nv$onFall(double heightDifference, boolean onGround, BlockState state, BlockPos pos, CallbackInfo ci) {
        if (!onGround) return;
        LivingEntity self = (LivingEntity) (Object) this;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null && self == mc.player && Optimization.shouldSkipLandingParticles()) {
            ci.cancel();
        }
    }

    @Inject(method = "playBlockFallSound", at = @At("HEAD"), cancellable = true)
    private void nv$onPlayBlockFallSound(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null && self == mc.player && Optimization.shouldSkipFallParticles()) {
            ci.cancel();
        }
    }

    @Inject(method = "tickCramming", at = @At("HEAD"), cancellable = true)
    private void nv$onTickCramming(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null && self == mc.player && Optimization.shouldSkipPushCheck()) {
            ci.cancel();
        }
    }

    @Inject(method = "animateDamage", at = @At("HEAD"), cancellable = true)
    private void nv$onAnimateDamage(float yaw, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (Optimization.shouldSkipHurtAnimation(self)) {
            ci.cancel();
        }
    }
}
