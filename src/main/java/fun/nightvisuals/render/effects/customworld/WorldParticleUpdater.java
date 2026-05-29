package fun.nightvisuals.render.effects.customworld;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;

import java.util.Iterator;
import java.util.List;
import java.util.Random;

public final class WorldParticleUpdater {

    private static final int   MAX_ACTIVE_PARTICLES = 220;
    private static final float COLLISION_DAMPING    = 0.7f;
    private static final float BOUNCE_DAMPING       = 0.4f;

    private final Random random = new Random();

    public void update(List<WorldParticle> particles, float lifetimeMs, float gravityValue,
                       double spawnRadius, int spawnAmount) {
        update(particles, lifetimeMs, gravityValue, spawnRadius, spawnAmount, 1.0f, 1.0f, "Обычный", 1.0f);
    }

    public void update(List<WorldParticle> particles, float lifetimeMs, float gravityValue,
                       double spawnRadius, int spawnAmount,
                       float speedMul, float fallMul, String moveMode, float spread) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;

        long now = System.currentTimeMillis();

        Iterator<WorldParticle> iterator = particles.iterator();
        while (iterator.hasNext()) {
            if ((now - iterator.next().startTime) > lifetimeMs) iterator.remove();
        }

        if (random.nextInt(3) == 0 && particles.size() < MAX_ACTIVE_PARTICLES) {
            int spawnCount = Math.min(spawnAmount, MAX_ACTIVE_PARTICLES - particles.size());
            for (int i = 0; i < spawnCount; i++) {
                double spreadFactor = spawnRadius * (0.5 + spread * 0.5);
                double px = mc.player.getX() + (random.nextDouble() - 0.5) * spreadFactor * 2.0;
                double py = mc.player.getY() + 15 + (random.nextDouble() * 5);
                double pz = mc.player.getZ() + (random.nextDouble() - 0.5) * spreadFactor * 2.0;
                WorldParticle p = new WorldParticle(px, py, pz, now, random);
                p.moveMode = moveMode;
                // scale initial horizontal velocity by speed
                p.motX *= speedMul;
                p.motZ *= speedMul;
                particles.add(p);
            }
        }

        for (WorldParticle p : particles) {
            p.prevX = p.x;
            p.prevY = p.y;
            p.prevZ = p.z;

            p.motY -= gravityValue * 0.5f * fallMul;
            if (p.motY < -0.5f * fallMul) p.motY = -0.5f * fallMul;

            if ("Физика".equals(p.moveMode)) {
                movePhysics(p, speedMul, fallMul);
            } else {
                moveSimple(p, speedMul, fallMul);
            }

            p.motX *= 0.92;
            p.motZ *= 0.92;

            if (!p.onGround) {
                p.rotation += p.rotSpeed;
            }
        }
    }

    private static void movePhysics(WorldParticle p, float speedMul, float fallMul) {
        double radius = 0.08;
        int steps = 3;
        double sx  = p.motX * speedMul / steps;
        double sy  = p.motY * fallMul  / steps;
        double sz  = p.motZ * speedMul / steps;
        boolean ground = false;

        for (int s = 0; s < steps; s++) {
            double ny = p.y + sy;
            if (isSolid(p.x, ny + (sy < 0 ? -radius : radius), p.z)) {
                if (sy < 0) p.y = Math.floor(p.y - radius) + 1.0 + radius;
                else        p.y = Math.ceil(p.y + radius) - 1.0 - radius;
                p.motY = -p.motY * BOUNCE_DAMPING;
                sy = p.motY * fallMul / steps;
                if (Math.abs(p.motY) < 0.03) { p.motY = 0; sy = 0; ground = true; }
            } else { p.y = ny; }

            double nx = p.x + sx;
            if (isSolid(nx + (sx < 0 ? -radius : radius), p.y, p.z)) {
                p.motX = -p.motX * COLLISION_DAMPING; sx = p.motX * speedMul / steps;
            } else { p.x = nx; }

            double nz = p.z + sz;
            if (isSolid(p.x, p.y, nz + (p.motZ < 0 ? -radius : radius))) {
                p.motZ = -p.motZ * COLLISION_DAMPING; sz = p.motZ * speedMul / steps;
            } else { p.z = nz; }
        }
        p.onGround = ground;
        if (ground) { p.motX *= 0.7; p.motZ *= 0.7; }
    }

    private static void moveSimple(WorldParticle p, float speedMul, float fallMul) {
        double radius = 0.08;

        double my = p.motY * fallMul;
        double ny = p.y + my;
        if (isSolid(p.x, ny + (my < 0 ? -radius : radius), p.z)) {
            p.motY = 0;
            p.onGround = true;
        } else {
            p.y = ny;
            p.onGround = false;
        }

        double mx = p.motX * speedMul;
        double nx = p.x + mx;
        if (!isSolid(nx + (mx < 0 ? -radius : radius), p.y, p.z)) p.x = nx;
        else p.motX *= -COLLISION_DAMPING;

        double mz = p.motZ * speedMul;
        double nz = p.z + mz;
        if (!isSolid(p.x, p.y, nz + (mz < 0 ? -radius : radius))) p.z = nz;
        else p.motZ *= -COLLISION_DAMPING;
    }

    private static boolean isSolid(double x, double y, double z) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return false;
        BlockPos   pos   = BlockPos.ofFloored(x, y, z);
        BlockState state = mc.world.getBlockState(pos);
        if (state.isAir()) return false;
        VoxelShape vs = state.getCollisionShape(mc.world, pos);
        if (vs.isEmpty()) return false;
        return vs.getBoundingBox().offset(pos).contains(x, y, z);
    }
}
