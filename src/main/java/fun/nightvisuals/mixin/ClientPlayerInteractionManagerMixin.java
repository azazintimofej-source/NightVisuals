package fun.nightvisuals.mixin;

import fun.nightvisuals.trackers.AttackTracker;
import fun.nightvisuals.event.HitEventDispatcher;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerInteractionManager.class)
public class ClientPlayerInteractionManagerMixin {

    @Inject(method = "attackEntity", at = @At("HEAD"))
    private void onAttack(PlayerEntity player, Entity target, CallbackInfo ci) {
        if (!(target instanceof LivingEntity living)) return;

        AttackTracker.markAttacked(
                living.getId(),
                living.getX(),
                living.getY(),
                living.getZ(),
                living.getHeight()
        );

        float cooldown = player.getAttackCooldownProgress(0.5F);
        boolean fullCharge = cooldown > 0.9F;
        
        boolean isFalling = player.fallDistance > 0.0F || player.getVelocity().y < 0.0;
        
        boolean isCrit = fullCharge
                && isFalling
                && !player.isOnGround()
                && !player.isClimbing()
                && !player.isTouchingWater()
                && !player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.BLINDNESS)
                && !player.hasVehicle()
                && !player.isSprinting();

        HitEventDispatcher.dispatch(target, isCrit);
    }
}