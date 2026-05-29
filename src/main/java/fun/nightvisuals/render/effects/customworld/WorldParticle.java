package fun.nightvisuals.render.effects.customworld;

import java.util.Random;

public class WorldParticle {
    public double x, y, z, prevX, prevY, prevZ, motX, motY, motZ;
    public float rotation, rotSpeed;
    public long startTime;
    public boolean onGround;
    /** "Физика" or "Обычный" — controls collision mode in updater */
    public String moveMode = "Обычный";

    public WorldParticle(double x, double y, double z, long startTime, Random random) {
        this.x = this.prevX = x;
        this.y = this.prevY = y;
        this.z = this.prevZ = z;
        this.startTime = startTime;
        this.motX = (random.nextDouble() - 0.5) * 0.1;
        this.motY = -0.1;
        this.motZ = (random.nextDouble() - 0.5) * 0.1;
        this.rotation = random.nextFloat() * 360f;
        this.rotSpeed = random.nextFloat() * 10f;
    }
}
