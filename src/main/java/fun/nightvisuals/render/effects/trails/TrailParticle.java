package fun.nightvisuals.render.effects.trails;

import net.minecraft.util.math.Vec3d;

public final class TrailParticle {
    public final Vec3d      origin;
    public final Vec3d      velocity;
    public final long       spawnTime;
    public final long       lifetime;
    public final float      initialRotation;
    public final float      rotationSpeed;
    public final TrailShape shape;
    public final float      colorOffset;

    public TrailParticle(Vec3d origin, Vec3d velocity, long spawnTime, long lifetime,
                         float initialRotation, float rotationSpeed,
                         TrailShape shape, float colorOffset) {
        this.origin          = origin;
        this.velocity        = velocity;
        this.spawnTime       = spawnTime;
        this.lifetime        = lifetime;
        this.initialRotation = initialRotation;
        this.rotationSpeed   = rotationSpeed;
        this.shape           = shape;
        this.colorOffset     = colorOffset;
    }
}