package fun.nightvisuals.render.effects.move;

import java.util.Random;

public class MoveParticleState {
    private static final Random RANDOM = new Random();

    public double x, y, z, prevX, prevY, prevZ;
    public float  rotation, prevRotation, rotationSpeed;
    public double motionY;
    public final long startTime;

    public MoveParticleState(double x, double y, double z) {
        this.x = this.prevX = x;
        this.y = this.prevY = y;
        this.z = this.prevZ = z;
        this.startTime    = System.currentTimeMillis();
        this.motionY      = RANDOM.nextDouble() * 0.005 + 0.002;
        this.rotation     = this.prevRotation = RANDOM.nextFloat() * 360f;
        this.rotationSpeed = (RANDOM.nextFloat() - 0.5f) * 8f;
    }

    public void tick() {
        prevX = x; prevY = y; prevZ = z;
        prevRotation = rotation;
        y        += motionY;
        rotation += rotationSpeed;
    }
}