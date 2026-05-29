package fun.nightvisuals.mixin;

import fun.nightvisuals.event.HitEventDispatcher;
import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.render.HitSounds;
import fun.nightvisuals.module.utilities.ShiftTab;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntity.class)
public class MixinPlayerEntity {

    @Inject(method = "attack", at = @At("HEAD"))
    private void onAttack(Entity target, CallbackInfo ci) {
        PlayerEntity player = (PlayerEntity) (Object) this;
        if (player != MinecraftClient.getInstance().player) return;
        if (!player.getWorld().isClient || target == null) return;
        if (!(target instanceof LivingEntity)) return;

        float h = player.getAttackCooldownProgress(0.5F);
        boolean bl = h > 0.9F;
        boolean isFalling = player.fallDistance > 0.0F || player.getVelocity().y < 0.0;
        boolean isCrit = bl
                && isFalling
                && !player.isOnGround()
                && !player.isClimbing()
                && !player.isTouchingWater()
                && !player.hasStatusEffect(StatusEffects.BLINDNESS)
                && !player.hasVehicle()
                && !player.isSprinting();

        // ShiftTab
        if (isCrit) {
            ShiftTab shiftTab = ModuleManager.getModule(ShiftTab.class);
            if (shiftTab != null) {
                shiftTab.onCritHit();
            }
        }

        // HitSounds
        HitSounds hs = ModuleManager.getModule(HitSounds.class);
        if (hs == null || !hs.isEnabled()) return;

        boolean isPlayerTarget = target instanceof PlayerEntity;
        if (!isPlayerTarget && !HitSounds.mobHit.get()) return;

        if (HitSounds.onlyCrit.get() && !isCrit) return;

        HitEventDispatcher.dispatch(target, true);
        hs.onHit();
    }
}