package fun.nightvisuals.render.effects.predictions;

import java.util.Random;
import java.util.UUID;

public class ProjParticle {
    private static final Random RANDOM = new Random();

    public double x, y, z;
    public long   startTime, spawnTime;
    public float  rotation, colorProgress;
    public UUID   parentUuid;

    public ProjParticle(double x, double y, double z, UUID parentUuid, long spawnTime, float colorProgress) {
        this.x           = x;
        this.y           = y;
        this.z           = z;
        this.parentUuid  = parentUuid;
        this.startTime   = System.currentTimeMillis();
        this.spawnTime   = spawnTime;
        this.rotation    = RANDOM.nextFloat() * 360f;
        this.colorProgress = colorProgress;
    }
}