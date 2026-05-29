package fun.nightvisuals.render.effects.move;

import fun.nightvisuals.module.visuals.MoveEffects;

import java.util.List;
import java.util.Random;

public final class MoveParticleSpawner {
    private static final Random RANDOM = new Random();
    private static final float MIN_DISTANCE_SQ = 0.12f * 0.12f;
    private static final int MAX_ATTEMPTS = 3;

    private MoveParticleSpawner() {}

    public static void spawnParticles(MoveEffects module,
                                      List<MoveParticleState> particles,
                                      double cx, double cy, double cz) {
        int count = (int) module.amount.getFloat();

        for (int i = 0; i < count; i++) {
            double px = 0, pz = 0;
            boolean found = false;

            for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
                px = cx + (RANDOM.nextDouble() - 0.5) * 0.5;
                pz = cz + (RANDOM.nextDouble() - 0.5) * 0.5;

                if (!isTooClose(particles, px, cy, pz)) {
                    found = true;
                    break;
                }
            }

            if (!found) continue;

            particles.add(new MoveParticleState(px, cy + 0.05, pz));
        }
    }

    private static boolean isTooClose(List<MoveParticleState> particles, double px, double py, double pz) {
        int start = Math.max(0, particles.size() - 16);
        for (int i = start; i < particles.size(); i++) {
            MoveParticleState p = particles.get(i);
            double dx = p.x - px;
            double dy = p.y - py;
            double dz = p.z - pz;
            if (dx * dx + dy * dy + dz * dz < MIN_DISTANCE_SQ) {
                return true;
            }
        }
        return false;
    }
}