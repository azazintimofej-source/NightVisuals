package fun.nightvisuals.mixin;

import fun.nightvisuals.event.HitEventDispatcher;
import fun.nightvisuals.event.LocalProjectileTracker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.AbstractWindChargeEntity;
import net.minecraft.util.hit.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractWindChargeEntity.class)
public abstract class AbstractWindChargeEntityMixin {

    @Inject(method = "onEntityHit", at = @At("HEAD"))
    private void onEntityHit(EntityHitResult entityHitResult, CallbackInfo ci) {
        AbstractWindChargeEntity projectile = (AbstractWindChargeEntity)(Object)this;
        if (!projectile.getWorld().isClient) return;

        Entity localPlayer = MinecraftClient.getInstance().player;
        if (localPlayer == null) return;
        if (projectile.getOwner() != localPlayer && !LocalProjectileTracker.isMarked(projectile)) return;

        HitEventDispatcher.dispatch(entityHitResult.getEntity(), false);
        LocalProjectileTracker.unmark(projectile);
    }
}