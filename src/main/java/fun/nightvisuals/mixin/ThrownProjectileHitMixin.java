package fun.nightvisuals.mixin;

import fun.nightvisuals.event.HitEventDispatcher;
import fun.nightvisuals.event.LocalProjectileTracker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.thrown.EggEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.entity.projectile.thrown.SnowballEntity;
import net.minecraft.util.hit.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({SnowballEntity.class, EggEntity.class, EnderPearlEntity.class})
public abstract class ThrownProjectileHitMixin {

    @Inject(method = "onEntityHit", at = @At("HEAD"))
    private void onEntityHit(EntityHitResult entityHitResult, CallbackInfo ci) {
        Entity projectile = (Entity)(Object)this;
        if (!projectile.getWorld().isClient) return;

        Entity localPlayer = MinecraftClient.getInstance().player;
        if (localPlayer == null) return;
        if (!(projectile instanceof ProjectileEntity p)) return;
        if (p.getOwner() != localPlayer && !LocalProjectileTracker.isMarked(projectile)) return;

        HitEventDispatcher.dispatch(entityHitResult.getEntity(), false);
        LocalProjectileTracker.unmark(projectile);
    }
}
