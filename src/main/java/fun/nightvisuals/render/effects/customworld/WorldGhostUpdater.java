package fun.nightvisuals.render.effects.customworld;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;

import java.util.List;
import java.util.Random;

public final class WorldGhostUpdater {

    private final Random random = new Random();

    private static final double VELOCITY_SMOOTHING = 0.05;
    private static final double MIN_HEIGHT_ABOVE_GROUND = 2.5;
    private static final double MAX_HEIGHT_ABOVE_PLAYER = 10.0;
    private static final double GHOST_HITBOX_RADIUS = 1.2;
    private static final double PUNCH_HITBOX_RADIUS = 2.5;

    private static final long FLEE_DURATION = 800;
    private static final long DYING_DURATION = 600;
    private static final long RELOCATE_DURATION = 1200;

    public void update(List<GhostPoint> ghostPoints, int desiredCount, double spawnRadius, float speedMul) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;

        while (ghostPoints.size() < desiredCount) {
            ghostPoints.add(spawnGhost(mc, spawnRadius, speedMul));
        }
        while (ghostPoints.size() > desiredCount) {
            ghostPoints.removeLast();
        }

        double playerX = mc.player.getX();
        double playerY = mc.player.getY();
        double playerZ = mc.player.getZ();
        double baseSpeed = 0.04 * speedMul;
        double maxSpeed = 0.08 * speedMul;
        float minSeparation = 5.0f;

        for (int i = 0; i < ghostPoints.size(); i++) {
            GhostPoint gp = ghostPoints.get(i);

            switch (gp.state) {
                case FLEEING -> { updateFleeing(mc, gp); continue; }
                case DYING -> { updateDying(mc, gp, spawnRadius, speedMul); continue; }
                case RELOCATING -> { updateRelocating(gp); continue; }
                default -> {}
            }

            if (checkProjectileHit(mc, gp)) {
                startDying(mc, gp, spawnRadius, speedMul);
                continue;
            }

            if (checkPlayerPunch(mc, gp)) {
                startFleeing(mc, gp);
                continue;
            }

            double dx = playerX - gp.x;
            double dz = playerZ - gp.z;
            double distH = Math.sqrt(dx * dx + dz * dz);
            if (distH > spawnRadius * 3.0) {
                startRelocating(mc, gp, spawnRadius, speedMul);
                continue;
            }

            gp.prevX = gp.x;
            gp.prevY = gp.y;
            gp.prevZ = gp.z;

            double desiredVelX = gp.velX;
            double desiredVelY = gp.velY;
            double desiredVelZ = gp.velZ;

            float t = (float) (System.currentTimeMillis() / 1000.0) + gp.timeOffset;

            double wanderAngle = t * 0.08 * speedMul + gp.timeOffset * 2.1;
            double wanderStrength = 0.003 * speedMul;
            desiredVelX += Math.cos(wanderAngle) * wanderStrength;
            desiredVelZ += Math.sin(wanderAngle * 1.3 + 1.7) * wanderStrength;
            desiredVelY += Math.sin(t * 0.06 + gp.timeOffset * 3.1) * 0.0008 * speedMul;

            double horizSpeed = Math.sqrt(desiredVelX * desiredVelX + desiredVelZ * desiredVelZ);
            if (horizSpeed > 0.001) {
                double speedCorrection = baseSpeed / horizSpeed;
                desiredVelX = desiredVelX * 0.98 + desiredVelX * speedCorrection * 0.02;
                desiredVelZ = desiredVelZ * 0.98 + desiredVelZ * speedCorrection * 0.02;
            }

            if (distH > spawnRadius * 0.6) {
                double overflow = (distH - spawnRadius * 0.6) / spawnRadius;
                double pull = overflow * overflow * 0.015;
                desiredVelX += (dx / distH) * pull;
                desiredVelZ += (dz / distH) * pull;
            }

            double[] avoidance = computeWallAvoidance(mc, gp, desiredVelX, desiredVelZ);
            desiredVelX = avoidance[0];
            desiredVelZ = avoidance[1];
            desiredVelY += avoidance[2];

            double groundY = findGroundY(mc, gp.x, gp.z);
            double minY = groundY + MIN_HEIGHT_ABOVE_GROUND;
            double maxY = playerY + MAX_HEIGHT_ABOVE_PLAYER;

            if (gp.y < minY) {
                desiredVelY += (minY - gp.y) * 0.025;
            } else if (gp.y > maxY) {
                desiredVelY -= (gp.y - maxY) * 0.025;
            }

            desiredVelY *= 0.94;

            for (int j = i + 1; j < ghostPoints.size(); j++) {
                GhostPoint other = ghostPoints.get(j);
                double sx = gp.x - other.x;
                double sy = gp.y - other.y;
                double sz = gp.z - other.z;
                double sDist = Math.sqrt(sx * sx + sy * sy + sz * sz);
                if (sDist < minSeparation && sDist > 0.01) {
                    double force = (minSeparation - sDist) / sDist * 0.008;
                    desiredVelX += sx * force;
                    desiredVelZ += sz * force;
                    other.velX -= sx * force;
                    other.velZ -= sz * force;
                }
            }

            double speed = Math.sqrt(desiredVelX * desiredVelX + desiredVelY * desiredVelY + desiredVelZ * desiredVelZ);
            if (speed > maxSpeed) {
                double scale = maxSpeed / speed;
                desiredVelX *= scale;
                desiredVelY *= scale;
                desiredVelZ *= scale;
            }

            gp.velX += (desiredVelX - gp.velX) * VELOCITY_SMOOTHING;
            gp.velY += (desiredVelY - gp.velY) * VELOCITY_SMOOTHING;
            gp.velZ += (desiredVelZ - gp.velZ) * VELOCITY_SMOOTHING;

            double nextX = gp.x + gp.velX;
            double nextY = gp.y + gp.velY;
            double nextZ = gp.z + gp.velZ;

            if (hasSolidCollision(mc, BlockPos.ofFloored(nextX, gp.y, gp.z))) {
                gp.velX *= -0.1;
                nextX = gp.x;
            }
            if (hasSolidCollision(mc, BlockPos.ofFloored(gp.x, nextY, gp.z))) {
                gp.velY = Math.abs(gp.velY) * 0.05;
                nextY = gp.y;
            }
            if (hasSolidCollision(mc, BlockPos.ofFloored(gp.x, gp.y, nextZ))) {
                gp.velZ *= -0.1;
                nextZ = gp.z;
            }

            gp.x = nextX;
            gp.y = nextY;
            gp.z = nextZ;

            gp.stateAlpha = MathHelper.lerp(0.1f, gp.stateAlpha, 1f);
            gp.pushTrail();
            gp.updateSmoothedPosition();
        }
    }

    private void startFleeing(MinecraftClient mc, GhostPoint gp) {
        gp.setState(GhostPoint.State.FLEEING);
        double dx = gp.x - mc.player.getX();
        double dz = gp.z - mc.player.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist < 0.01) { dx = 1; dz = 0; dist = 1; }
        gp.fleeVelX = (dx / dist) * 0.25;
        gp.fleeVelZ = (dz / dist) * 0.25;
        gp.velY = 0.08;
    }

    private void updateFleeing(MinecraftClient mc, GhostPoint gp) {
        long age = gp.getStateAge();
        float progress = Math.min(1f, age / (float) FLEE_DURATION);

        gp.prevX = gp.x;
        gp.prevY = gp.y;
        gp.prevZ = gp.z;

        double decel = 1.0 - progress * 0.7;
        double nextX = gp.x + gp.fleeVelX * decel;
        double nextZ = gp.z + gp.fleeVelZ * decel;

        if (hasSolidCollision(mc, BlockPos.ofFloored(nextX, gp.y, gp.z))) {
            gp.fleeVelX *= -0.3;
            nextX = gp.x;
        }
        if (hasSolidCollision(mc, BlockPos.ofFloored(gp.x, gp.y, nextZ))) {
            gp.fleeVelZ *= -0.3;
            nextZ = gp.z;
        }

        gp.x = nextX;
        gp.y += gp.velY * (1.0 - progress);
        gp.z = nextZ;

        gp.stateAlpha = 1f;
        gp.pushTrail();
        gp.updateSmoothedPosition();

        if (age >= FLEE_DURATION) {
            gp.velX = gp.fleeVelX * 0.3;
            gp.velZ = gp.fleeVelZ * 0.3;
            gp.velY = 0;
            gp.setState(GhostPoint.State.ALIVE);
        }
    }

    private void startDying(MinecraftClient mc, GhostPoint gp, double spawnRadius, float speedMul) {
        gp.setState(GhostPoint.State.DYING);
        double angle = random.nextDouble() * Math.PI * 2;
        double dist = spawnRadius * 0.3 + random.nextDouble() * spawnRadius * 0.4;
        gp.targetX = mc.player.getX() + Math.cos(angle) * dist;
        gp.targetZ = mc.player.getZ() + Math.sin(angle) * dist;
        gp.targetY = findGroundY(mc, gp.targetX, gp.targetZ) + 3.0 + random.nextDouble() * 3.0;
    }

    private void updateDying(MinecraftClient mc, GhostPoint gp, double spawnRadius, float speedMul) {
        long age = gp.getStateAge();
        float progress = Math.min(1f, age / (float) DYING_DURATION);

        gp.prevX = gp.x;
        gp.prevY = gp.y;
        gp.prevZ = gp.z;

        gp.stateAlpha = 1f - progress;
        gp.y += 0.02 * (1f - progress);

        gp.pushTrail();
        gp.updateSmoothedPosition();

        if (age >= DYING_DURATION) {
            gp.setState(GhostPoint.State.RELOCATING);
            gp.stateAlpha = 0f;
        }
    }

    private void startRelocating(MinecraftClient mc, GhostPoint gp, double spawnRadius, float speedMul) {
        gp.setState(GhostPoint.State.RELOCATING);
        gp.stateAlpha = Math.min(gp.stateAlpha, 0.5f);
        double angle = random.nextDouble() * Math.PI * 2;
        double dist = spawnRadius * 0.3 + random.nextDouble() * spawnRadius * 0.4;
        gp.targetX = mc.player.getX() + Math.cos(angle) * dist;
        gp.targetZ = mc.player.getZ() + Math.sin(angle) * dist;
        gp.targetY = findGroundY(mc, gp.targetX, gp.targetZ) + 3.0 + random.nextDouble() * 3.0;
    }

    private void updateRelocating(GhostPoint gp) {
        long age = gp.getStateAge();
        float progress = Math.min(1f, age / (float) RELOCATE_DURATION);

        gp.prevX = gp.x;
        gp.prevY = gp.y;
        gp.prevZ = gp.z;

        float eased = easeInOutCubic(progress);
        gp.x += (gp.targetX - gp.x) * eased * 0.08;
        gp.y += (gp.targetY - gp.y) * eased * 0.08;
        gp.z += (gp.targetZ - gp.z) * eased * 0.08;

        if (progress > 0.4f) {
            gp.stateAlpha = MathHelper.lerp(0.08f, gp.stateAlpha, 1f);
        } else {
            gp.stateAlpha = MathHelper.lerp(0.1f, gp.stateAlpha, 0f);
        }

        gp.pushTrail();
        gp.updateSmoothedPosition();

        if (age >= RELOCATE_DURATION) {
            gp.x = gp.targetX;
            gp.y = gp.targetY;
            gp.z = gp.targetZ;
            gp.smoothedX = gp.x;
            gp.smoothedY = gp.y;
            gp.smoothedZ = gp.z;
            gp.velX = 0;
            gp.velY = 0;
            gp.velZ = 0;
            gp.stateAlpha = 0.01f;
            gp.setState(GhostPoint.State.ALIVE);
            for (int i = 0; i < GhostPoint.TRAIL_LENGTH; i++) {
                gp.trailX[i] = gp.x;
                gp.trailY[i] = gp.y;
                gp.trailZ[i] = gp.z;
            }
            gp.trailIndex = 0;
            gp.trailFilled = false;
        }
    }

    private float easeInOutCubic(float t) {
        return t < 0.5f ? 4f * t * t * t : 1f - (float) Math.pow(-2f * t + 2f, 3) / 2f;
    }

    private boolean checkProjectileHit(MinecraftClient mc, GhostPoint gp) {
        if (mc.world == null) return false;
        Box hitbox = new Box(
                gp.x - GHOST_HITBOX_RADIUS, gp.y - GHOST_HITBOX_RADIUS, gp.z - GHOST_HITBOX_RADIUS,
                gp.x + GHOST_HITBOX_RADIUS, gp.y + GHOST_HITBOX_RADIUS, gp.z + GHOST_HITBOX_RADIUS
        );
        for (Entity entity : mc.world.getEntities()) {
            if (entity instanceof ProjectileEntity && entity.isAlive()) {
                if (hitbox.contains(entity.getX(), entity.getY(), entity.getZ())) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean checkPlayerPunch(MinecraftClient mc, GhostPoint gp) {
        if (mc.player == null) return false;
        if (!mc.player.handSwinging) return false;

        double dx = gp.x - mc.player.getX();
        double dy = gp.y - (mc.player.getY() + mc.player.getStandingEyeHeight());
        double dz = gp.z - mc.player.getZ();
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (dist > PUNCH_HITBOX_RADIUS) return false;

        float yaw = mc.player.getYaw();
        float pitch = mc.player.getPitch();
        double lookX = -Math.sin(Math.toRadians(yaw)) * Math.cos(Math.toRadians(pitch));
        double lookY = -Math.sin(Math.toRadians(pitch));
        double lookZ = Math.cos(Math.toRadians(yaw)) * Math.cos(Math.toRadians(pitch));

        double dot = (dx * lookX + dy * lookY + dz * lookZ) / dist;
        return dot > 0.5;
    }

    private double[] computeWallAvoidance(MinecraftClient mc, GhostPoint gp,
                                          double velX, double velZ) {
        if (mc.world == null) return new double[]{velX, velZ, 0};

        double avoidX = 0;
        double avoidZ = 0;
        double verticalBoost = 0;
        double probeDistance = 1.8;

        for (int dir = 0; dir < 8; dir++) {
            double angle = dir * Math.PI / 4.0;
            double probeX = gp.x + Math.cos(angle) * probeDistance;
            double probeZ = gp.z + Math.sin(angle) * probeDistance;

            if (hasSolidCollision(mc, BlockPos.ofFloored(probeX, gp.y, probeZ))) {
                double pushStrength = 0.012;
                avoidX -= Math.cos(angle) * pushStrength;
                avoidZ -= Math.sin(angle) * pushStrength;
            }

            if (hasSolidCollision(mc, BlockPos.ofFloored(probeX, gp.y + 1, probeZ))) {
                avoidX -= Math.cos(angle) * 0.006;
                avoidZ -= Math.sin(angle) * 0.006;
                verticalBoost += 0.003;
            }
        }

        double speed = Math.sqrt(velX * velX + velZ * velZ);
        if (speed > 0.001) {
            double normX = velX / speed;
            double normZ = velZ / speed;
            double forwardDist = 2.5;

            for (int step = 1; step <= 3; step++) {
                double checkX = gp.x + normX * forwardDist * step * 0.5;
                double checkZ = gp.z + normZ * forwardDist * step * 0.5;

                if (hasSolidCollision(mc, BlockPos.ofFloored(checkX, gp.y, checkZ))) {
                    double deflectStrength = 0.02 / step;
                    avoidX += -normZ * deflectStrength;
                    avoidZ += normX * deflectStrength;
                    verticalBoost += 0.005;
                    break;
                }
            }
        }

        if (hasSolidCollision(mc, BlockPos.ofFloored(gp.x, gp.y - 1.5, gp.z))) {
            verticalBoost += 0.008;
        }

        return new double[]{velX + avoidX, velZ + avoidZ, verticalBoost};
    }

    private boolean hasSolidCollision(MinecraftClient mc, BlockPos pos) {
        if (mc.world == null) return false;
        BlockState state = mc.world.getBlockState(pos);
        return !state.getCollisionShape(mc.world, pos).isEmpty();
    }

    private GhostPoint spawnGhost(MinecraftClient mc, double spawnRadius, float speedMul) {
        double angle = random.nextDouble() * Math.PI * 2;
        double dist = 4.0 + random.nextDouble() * spawnRadius * 0.5;
        double px = mc.player.getX() + Math.cos(angle) * dist;
        double pz = mc.player.getZ() + Math.sin(angle) * dist;
        double py = findGroundY(mc, px, pz) + 3.0 + random.nextDouble() * 3.0;

        BlockPos spawnPos = BlockPos.ofFloored(px, py, pz);
        if (hasSolidCollision(mc, spawnPos)) {
            py = findGroundY(mc, px, pz) + 4.0;
        }

        GhostPoint gp = new GhostPoint(px, py, pz, random.nextFloat() * 100f);
        double dir = random.nextDouble() * Math.PI * 2;
        double spd = (0.03 + random.nextDouble() * 0.03) * speedMul;
        gp.velX = Math.cos(dir) * spd;
        gp.velZ = Math.sin(dir) * spd;
        gp.velY = 0;
        return gp;
    }

    private double findGroundY(MinecraftClient mc, double x, double z) {
        if (mc.player == null || mc.world == null) return 64;
        BlockPos.Mutable pos = new BlockPos.Mutable((int) x, (int) mc.player.getY() + 15, (int) z);
        for (int i = 0; i < 30; i++) {
            pos.setY(pos.getY() - 1);
            if (hasSolidCollision(mc, pos)) {
                return pos.getY() + 1;
            }
        }
        return mc.player.getY();
    }
}
