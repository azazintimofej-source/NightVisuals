package fun.nightvisuals.render.effects.hitparticles;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;

import java.util.List;

public final class HitParticleUpdater {
    private HitParticleUpdater() {}

    public static void tick(IHitParticleConfig module, List<HitParticleState> particles) {
        long  now      = System.currentTimeMillis();
        long  maxLife  = module.getLifeTime();
        float grav     = module.getGravity();
        float sz       = module.getSize();
        float speedMul = module.getSpeed();
        float fallMul  = module.getFallSpeed();

        particles.removeIf(p -> (now - p.startTime) > maxLife);

        for (HitParticleState p : particles) {
            p.prevX = p.x; p.prevY = p.y; p.prevZ = p.z;
            p.prevRotation = p.rotation;

            syncEntity(p);

            p.motionY -= grav * 0.5f * fallMul;
            if (p.motionY < -0.5f * fallMul) p.motionY = -0.5f * fallMul;

            if (p.attachedEntityId >= 0) {
                p.x += p.motionX * speedMul;
                p.y += p.motionY;
                p.z += p.motionZ * speedMul;
                p.offsetX += p.motionX * speedMul;
                p.offsetY += p.motionY;
                p.offsetZ += p.motionZ * speedMul;
            } else if (p.moveMode.equals("Физика")) {
                movePhysics(p, sz, speedMul, fallMul);
            } else {
                moveSimple(p, sz * 0.4, speedMul, fallMul);
            }

            p.rotation     += p.rotationSpeed;
            p.motionX      *= 0.92;
            p.motionZ      *= 0.92;
            p.rotationSpeed *= 0.92;
        }
    }

    private static void syncEntity(HitParticleState p) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || p.attachedEntityId < 0) return;
        if (System.currentTimeMillis() - p.startTime > 550L) {
            p.attachedEntityId = -1; return;
        }
        Entity e = mc.world.getEntityById(p.attachedEntityId);
        if (e == null || !e.isAlive()) p.attachedEntityId = -1;
    }

    private static void movePhysics(HitParticleState p, float sz, float speedMul, float fallMul) {
        double radius  = sz * 0.5;
        boolean ground = false;
        int steps = 3;
        double sx  = p.motionX * speedMul / steps;
        double sy  = p.motionY * fallMul / steps;
        double sz2 = p.motionZ * speedMul / steps;

        for (int s = 0; s < steps; s++) {
            double ny = p.y + sy;
            if (isSolid(p.x, ny + (sy < 0 ? -radius : radius), p.z)) {
                if (sy < 0) p.y = Math.floor(p.y - radius) + 1.0 + radius;
                else        p.y = Math.ceil(p.y + radius) - 1.0 - radius;
                p.motionY = -p.motionY * 0.45f;
                sy = p.motionY * fallMul / steps;
                if (Math.abs(p.motionY) < 0.03) { p.motionY = 0; sy = 0; ground = true; }
            } else { p.y = ny; }

            double nx = p.x + sx;
            if (isSolid(nx + (sx < 0 ? -radius : radius), p.y, p.z)) {
                p.motionX = -p.motionX * 0.4f; sx = p.motionX * speedMul / steps;
            } else { p.x = nx; }

            double nz = p.z + sz2;
            if (isSolid(p.x, p.y, nz + (p.motionZ < 0 ? -radius : radius))) {
                p.motionZ = -p.motionZ * 0.4f; sz2 = p.motionZ * speedMul / steps;
            } else { p.z = nz; }
        }
        if (ground) { p.motionX *= 0.7; p.motionZ *= 0.7; }
    }

    private static void moveSimple(HitParticleState p, double radius, float speedMul, float fallMul) {
        double my = p.motionY * fallMul;
        double ny = p.y + my;
        if (isSolid(p.x, ny + (my < 0 ? -radius : radius), p.z)) p.motionY = 0;
        else p.y = ny;

        double mx = p.motionX * speedMul;
        double nx = p.x + mx;
        if (isSolid(nx + (mx < 0 ? -radius : radius), p.y, p.z)) p.motionX = 0;
        else p.x = nx;

        double mz = p.motionZ * speedMul;
        double nz = p.z + mz;
        if (isSolid(p.x, p.y, nz + (mz < 0 ? -radius : radius))) p.motionZ = 0;
        else p.z = nz;
    }

    private static boolean isSolid(double x, double y, double z) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return false;
        BlockPos    pos   = BlockPos.ofFloored(x, y, z);
        BlockState  state = mc.world.getBlockState(pos);
        if (state.isAir()) return false;
        VoxelShape  vs    = state.getCollisionShape(mc.world, pos);
        if (vs.isEmpty()) return false;
        return vs.getBoundingBox().offset(pos).contains(x, y, z);
    }
}
