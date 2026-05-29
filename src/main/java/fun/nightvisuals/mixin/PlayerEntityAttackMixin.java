package fun.nightvisuals.mixin;

import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.visuals.KillEffect;
import fun.nightvisuals.render.effects.killeffects.KillEffectState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityAttackMixin {

    @Unique
    private Vec3d nightvisuals_savedVelocity;
    @Unique
    private boolean nightvisuals_wasSprinting;

    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void onAttackHead(Entity target, CallbackInfo ci) {
        PlayerEntity player = (PlayerEntity) (Object) this;

        KillEffect killEffect = ModuleManager.getModule(KillEffect.class);
        if (killEffect != null && killEffect.isEnabled()) {
            if (target instanceof LivingEntity livingTarget) {
                KillEffectState.DissolveState dissolve = KillEffectState.getDissolveState(livingTarget.getId());
                if (dissolve != null) {
                    ci.cancel();
                    return;
                }
            }
        }
        if (player.getWorld().isClient()) {
            nightvisuals_savedVelocity = player.getVelocity();
            nightvisuals_wasSprinting = player.isSprinting();
        }
    }

    @Inject(method = "attack", at = @At("RETURN"))
    private void onAttackReturn(Entity target, CallbackInfo ci) {
        PlayerEntity player = (PlayerEntity) (Object) this;

        if (!player.getWorld().isClient()) return;

        if (nightvisuals_savedVelocity != null) {
            player.setVelocity(nightvisuals_savedVelocity);
            player.setSprinting(nightvisuals_wasSprinting);
            nightvisuals_savedVelocity = null;
        }
    }
}