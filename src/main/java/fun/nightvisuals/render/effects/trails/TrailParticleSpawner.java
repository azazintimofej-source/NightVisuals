package fun.nightvisuals.render.effects.trails;

import fun.nightvisuals.module.visuals.Trails;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class TrailParticleSpawner {
    private TrailParticleSpawner() {}

    public static void spawn(Trails module, List<TrailParticle> out,
                             Vec3d pos, List<TrailShape> shapes, long now) {
        MinecraftClient mc  = MinecraftClient.getInstance();
        float playerHeight  = mc.player.getHeight();
        float playerWidth   = mc.player.getWidth();
        int   count         = (int) module.particleCount.getFloat();
        float dur           = module.duration.getFloat();
        ThreadLocalRandom rng = ThreadLocalRandom.current();

        for (int i = 0; i < count; i++) {
            double px = pos.x + (rng.nextDouble() - 0.5) * playerWidth * 0.8;
            double py = pos.y + rng.nextDouble() * playerHeight;
            double pz = pos.z + (rng.nextDouble() - 0.5) * playerWidth * 0.8;
            double vx = (rng.nextDouble() - 0.5) * 0.01;
            double vy = rng.nextDouble() * 0.015 + 0.005;
            double vz = (rng.nextDouble() - 0.5) * 0.01;

            out.add(new TrailParticle(
                    new Vec3d(px, py, pz),
                    new Vec3d(vx, vy, vz),
                    now,
                    (long)(dur * (0.5f + rng.nextFloat() * 0.5f)),
                    rng.nextFloat() * 360f,
                    (rng.nextFloat() - 0.5f) * 4f,
                    shapes.get(rng.nextInt(shapes.size())),
                    rng.nextFloat()
            ));
        }
    }
}