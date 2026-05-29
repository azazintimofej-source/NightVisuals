package fun.nightvisuals.render.effects.hitparticles;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class HitParticleSpawner {
    private HitParticleSpawner() {}

    public static void spawnForEntity(IHitParticleConfig module, List<HitParticleState> out, Entity target) {
        if (target == null) return;
        Box box = target.getBoundingBox();
        spawn(module, out, box, box.getCenter(), target.getVelocity().multiply(0.35), target);
    }

    public static void spawnAt(IHitParticleConfig module, List<HitParticleState> out,
                               double x, double y, double z, double height) {
        float spread = module.getSpread();
        double radius = 0.18 + spread * 0.08;
        Box box = new Box(x - radius, y, z - radius,
                x + radius, y + Math.max(height, 0.6), z + radius);
        spawn(module, out, box, box.getCenter(), Vec3d.ZERO, null);
    }

    private static void spawn(IHitParticleConfig module, List<HitParticleState> out,
                              Box hitBox, Vec3d center,
                              Vec3d carriedVelocity, Entity attached) {
        int    count   = module.getAmount();
        float  spread  = module.getSpread();
        String moveMd  = module.getMoveMode();
        ThreadLocalRandom rng = ThreadLocalRandom.current();

        double w = Math.max(hitBox.maxX - hitBox.minX, 0.35);
        double h = Math.max(hitBox.maxY - hitBox.minY, 0.60);
        double d = Math.max(hitBox.maxZ - hitBox.minZ, 0.35);
        double padX = Math.min(w * 0.18, 0.12);
        double padZ = Math.min(d * 0.18, 0.12);

        for (int i = 0; i < count; i++) {
            double px = rand(rng, hitBox.minX + padX, hitBox.maxX - padX, center.x);
            double py = rand(rng, hitBox.minY + h * 0.22, hitBox.minY + h * 0.82, hitBox.minY + h * 0.5);
            double pz = rand(rng, hitBox.minZ + padZ, hitBox.maxZ - padZ, center.z);
            out.add(new HitParticleState(px, py, pz, moveMd,
                    HitParticleState.DEFAULT_BURST, carriedVelocity,
                    w, h, d, attached, spread));
        }
    }

    private static double rand(ThreadLocalRandom rng, double min, double max, double fallback) {
        return max > min ? min + rng.nextDouble() * (max - min) : fallback;
    }
}
