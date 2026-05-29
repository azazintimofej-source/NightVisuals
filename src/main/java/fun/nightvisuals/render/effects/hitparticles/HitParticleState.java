package fun.nightvisuals.render.effects.hitparticles;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.util.concurrent.ThreadLocalRandom;

public class HitParticleState {
    public static final Vec3d DEFAULT_BURST = new Vec3d(0.0, 0.15, 0.0);

    public double x, y, z, prevX, prevY, prevZ;
    public double motionX, motionY, motionZ;
    public double offsetX, offsetY, offsetZ;
    public double followOffsetX, followOffsetY, followOffsetZ;
    public double lastAttachedX, lastAttachedY, lastAttachedZ;
    public double entityPrevX, entityPrevY, entityPrevZ;
    public double entityCurrX, entityCurrY, entityCurrZ;
    public float  rotation, prevRotation, rotationSpeed;
    public String moveMode;
    public long   startTime;
    public int    attachedEntityId;

    public HitParticleState(double x, double y, double z,
                            String moveMode,
                            Vec3d burstDirection,
                            Vec3d carriedVelocity,
                            double hitWidth, double hitHeight, double hitDepth,
                            Entity attachedEntity,
                            float spreadValue) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();

        double angle       = rng.nextDouble() * Math.PI * 2;
        double speed       = (0.07 + rng.nextDouble() * 0.12) * (0.65 + spreadValue * 0.35);
        double widthJitter = Math.min(0.08 + hitWidth  * 0.06, 0.16) * spreadValue;
        double heightJitter= Math.min(0.05 + hitHeight * 0.03, 0.12) * spreadValue;
        double depthJitter = Math.min(0.08 + hitDepth  * 0.06, 0.16) * spreadValue;

        Vec3d normalized = burstDirection.lengthSquared() > 1e-5
                ? burstDirection.normalize() : DEFAULT_BURST;
        Vec3d radial = new Vec3d(Math.cos(angle), (rng.nextDouble() - 0.5) * 0.22, Math.sin(angle)).normalize();
        Vec3d combined = radial.multiply(0.55).add(normalized.multiply(0.85));
        if (combined.lengthSquared() < 1e-5)
            combined = new Vec3d(Math.cos(angle), 0.25, Math.sin(angle));
        combined = combined.normalize();

        this.x = this.prevX = x + (rng.nextDouble() - 0.5) * widthJitter;
        this.y = this.prevY = y + (rng.nextDouble() - 0.5) * heightJitter;
        this.z = this.prevZ = z + (rng.nextDouble() - 0.5) * depthJitter;
        this.moveMode  = moveMode;
        this.startTime = System.currentTimeMillis();

        if (attachedEntity != null) {
            this.attachedEntityId = attachedEntity.getId();
            Vec3d center = attachedEntity.getBoundingBox().getCenter();
            this.offsetX = this.x - center.x;
            this.offsetY = this.y - center.y;
            this.offsetZ = this.z - center.z;
            Vec3d lp = attachedEntity.getLerpedPos(1f);
            this.entityPrevX = this.entityCurrX = lp.x;
            this.entityPrevY = this.entityCurrY = lp.y;
            this.entityPrevZ = this.entityCurrZ = lp.z;

            if (attachedEntity instanceof PlayerEntity) {
                double pr = Math.max(0.18, Math.min(0.34,
                        Math.max(hitWidth, hitDepth) * 0.45 + 0.08 * spreadValue));
                double pa = rng.nextDouble() * Math.PI * 2;
                double py = (rng.nextDouble() - 0.5) * Math.min(0.42, hitHeight * 0.32);
                this.followOffsetX = Math.cos(pa) * pr;
                this.followOffsetY = py;
                this.followOffsetZ = Math.sin(pa) * pr;
                this.x = this.prevX = center.x + followOffsetX;
                this.y = this.prevY = center.y + followOffsetY;
                this.z = this.prevZ = center.z + followOffsetZ;
            } else {
                this.followOffsetX = this.x - center.x;
                this.followOffsetY = this.y - center.y;
                this.followOffsetZ = this.z - center.z;
            }
            this.offsetX = followOffsetX;
            this.offsetY = followOffsetY;
            this.offsetZ = followOffsetZ;
        } else {
            this.attachedEntityId = -1;
            this.lastAttachedX = x; this.lastAttachedY = y; this.lastAttachedZ = z;
            this.entityPrevX = this.entityCurrX = x;
            this.entityPrevY = this.entityCurrY = y;
            this.entityPrevZ = this.entityCurrZ = z;
        }

        this.motionX = combined.x * speed + carriedVelocity.x * 0.25;
        this.motionY = Math.max(0.05, 0.06 + rng.nextDouble() * 0.11
                + combined.y * 0.06) + carriedVelocity.y * 0.12;
        this.motionZ = combined.z * speed + carriedVelocity.z * 0.25;
        this.rotation = this.prevRotation = rng.nextFloat() * 360f;
        this.rotationSpeed = (rng.nextFloat() - 0.5f) * 8f;
    }
}