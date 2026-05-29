package fun.nightvisuals.mixin;

import fun.nightvisuals.event.EventBus;
import fun.nightvisuals.event.impl.EventMotion;
import fun.nightvisuals.module.utilities.Optimization;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {

    @Inject(method = "sendMovementPackets", at = @At("HEAD"))
    private void onSendMovementPackets(CallbackInfo ci) {
        ClientPlayerEntity player = (ClientPlayerEntity) (Object) this;

        float currentYaw = player.getYaw();
        float currentPitch = player.getPitch();
        boolean currentOnGround = player.isOnGround();

        EventMotion event = new EventMotion(currentYaw, currentPitch, currentOnGround);
        EventBus.post(event);

        player.setYaw(event.getYaw());
        player.setPitch(event.getPitch());
    }

    @Inject(method = "addCritParticles", at = @At("HEAD"), cancellable = true)
    private void nv$onAddCritParticles(Entity target, CallbackInfo ci) {
        if (Optimization.shouldSkipCritParticles()) {
            ci.cancel();
        }
    }

    @Inject(method = "addEnchantedHitParticles", at = @At("HEAD"), cancellable = true)
    private void nv$onAddEnchantedHitParticles(Entity target, CallbackInfo ci) {
        if (Optimization.shouldSkipEnchantHitParticles()) {
            ci.cancel();
        }
    }
}
