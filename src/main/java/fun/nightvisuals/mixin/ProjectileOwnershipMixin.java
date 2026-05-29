package fun.nightvisuals.mixin;

import fun.nightvisuals.event.HitEventDispatcher;
import fun.nightvisuals.event.LocalProjectileTracker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ProjectileEntity.class)
public abstract class ProjectileOwnershipMixin {

    @Inject(method = "tick", at = @At("TAIL"))
    private void onTick(CallbackInfo ci) {
        ProjectileEntity projectile = (ProjectileEntity)(Object)this;
        if (!projectile.getWorld().isClient) return;

        Entity localPlayer = MinecraftClient.getInstance().player;
        if (localPlayer == null) return;

        if (projectile.isRemoved()) {
            if (LocalProjectileTracker.isMarked(projectile)) {
                projectile.getWorld().getEntitiesByClass(
                                LivingEntity.class,
                                projectile.getBoundingBox().expand(3.0),
                                e -> e != localPlayer
                        ).stream()
                        .min((a, b) -> Double.compare(
                                a.squaredDistanceTo(projectile),
                                b.squaredDistanceTo(projectile)
                        ))
                        .ifPresent(target -> {
                            LocalProjectileTracker.markHitTarget(target);
                            HitEventDispatcher.dispatch(target, false);
                        });

                LocalProjectileTracker.unmark(projectile);
            }
            return;
        }

        if (projectile.age < 2) return;

        if (projectile.getOwner() == localPlayer) {
            LocalProjectileTracker.mark(projectile);
        } else if (shouldTreatAsLocalProjectile(projectile, localPlayer)) {
            LocalProjectileTracker.mark(projectile);
        }
    }

    private static boolean shouldTreatAsLocalProjectile(ProjectileEntity projectile, Entity localPlayer) {
        Vec3d eyePos = localPlayer.getCameraPosVec(1.0f);
        Vec3d lookVec = localPlayer.getRotationVec(1.0f).normalize();
        Vec3d velocity = projectile.getVelocity();
        Vec3d currentPos = projectile.getPos();

        if (velocity.lengthSquared() < 0.0001) {
            return false;
        }

        Vec3d predictedStart = currentPos.subtract(velocity.normalize().multiply(1.1));
        Vec3d releasePos = getApproxReleasePos(localPlayer, lookVec);

        boolean nearRelease = predictedStart.distanceTo(releasePos) < 1.8;
        boolean nearEye = currentPos.distanceTo(eyePos) < 2.5;
        boolean movingFromView = velocity.normalize().dotProduct(lookVec) > 0.3;

        return (nearRelease || nearEye) && movingFromView;
    }

    private static Vec3d getApproxReleasePos(Entity localPlayer, Vec3d lookVec) {
        float yawRad = localPlayer.getYaw(1.0f) * 0.017453292F;
        double rightX = Math.cos(yawRad);
        double rightZ = Math.sin(yawRad);
        double side = -0.22;

        return new Vec3d(
                localPlayer.getX() + lookVec.x * 0.25 + rightX * side,
                localPlayer.getEyeY() + lookVec.y * 0.25 - 0.12,
                localPlayer.getZ() + lookVec.z * 0.25 + rightZ * side
        );
    }
}