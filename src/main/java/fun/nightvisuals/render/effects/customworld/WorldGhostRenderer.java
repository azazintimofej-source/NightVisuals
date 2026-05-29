package fun.nightvisuals.render.effects.customworld;

import fun.nightvisuals.render.core.NVRenderSystem;
import fun.nightvisuals.render.effects.targetesp.TargetAuraRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.awt.Color;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class WorldGhostRenderer {

    private static final Map<Integer, Float> wallVisibility = new HashMap<>();
    private static final float WALL_FADE_SPEED = 0.06f;

    private WorldGhostRenderer() {}

    public static void render(List<GhostPoint> ghostPoints, Vec3d camPos,
                              Color c1, Color c2, float ghostSize, double maxRenderDist) {
        if (ghostPoints.isEmpty()) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        double maxDistSq = maxRenderDist * maxRenderDist;
        boolean needAdditive = !ShapeResolver.hasDarkColor(c1, c2);
        NVRenderSystem.begin3D(needAdditive ? NVRenderSystem.BlendMode.ADDITIVE : NVRenderSystem.BlendMode.NORMAL);

        for (int i = 0; i < ghostPoints.size(); i++) {
            GhostPoint gp = ghostPoints.get(i);

            if (gp.state == GhostPoint.State.RELOCATING) continue;

            double rx = gp.smoothedX;
            double ry = gp.smoothedY;
            double rz = gp.smoothedZ;

            double dx = rx - camPos.x;
            double dy = ry - camPos.y;
            double dz = rz - camPos.z;
            if ((dx * dx + dy * dy + dz * dz) > maxDistSq) continue;

            double trailSpread = getTrailSpread(gp);
            if (trailSpread < 0.3) continue;
            float spreadAlpha = 1f;
            if (trailSpread < 1.2) {
                spreadAlpha = (float) ((trailSpread - 0.3) / 0.9);
            }

            boolean visible = isVisible(mc, camPos, new Vec3d(rx, ry, rz));
            float prevWallAlpha = wallVisibility.getOrDefault(i, visible ? 1f : 0f);
            float targetWallAlpha = visible ? 1f : 0f;
            float wallAlpha = prevWallAlpha + (targetWallAlpha - prevWallAlpha) * WALL_FADE_SPEED;
            wallVisibility.put(i, wallAlpha);

            float finalAlpha = wallAlpha * gp.stateAlpha * spreadAlpha;
            if (finalAlpha < 0.01f) continue;

            double velLen = Math.sqrt(gp.velX * gp.velX + gp.velY * gp.velY + gp.velZ * gp.velZ);
            if (velLen > 0.005) {
                double distToCam = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (distToCam > 0.1) {
                    double camDirX = dx / distToCam;
                    double camDirY = dy / distToCam;
                    double camDirZ = dz / distToCam;
                    double moveX = gp.velX / velLen;
                    double moveY = gp.velY / velLen;
                    double moveZ = gp.velZ / velLen;
                    double dot = Math.abs(camDirX * moveX + camDirY * moveY + camDirZ * moveZ);
                    if (dot > 0.75) {
                        float perspectiveFade = (float) ((dot - 0.75) / 0.25);
                        finalAlpha *= (1f - perspectiveFade * 0.85f);
                        if (finalAlpha < 0.02f) continue;
                    }
                }
            }

            float[] points = TargetAuraRenderer.generateTrailPoints(
                    gp.trailX, gp.trailY, gp.trailZ,
                    gp.trailIndex, gp.trailFilled,
                    rx, ry, rz);

            if (points.length < 8) continue;

            int color1 = applyAlpha(c1.getRGB() | 0xFF000000, finalAlpha);
            int color2 = applyAlpha(c2.getRGB() | 0xFF000000, finalAlpha);
            TargetAuraRenderer.renderGhostFromPoints(
                    camPos, points, ghostSize, 0.5f * finalAlpha,
                    color1, color2);
        }

        if (wallVisibility.size() > ghostPoints.size() + 10) {
            wallVisibility.keySet().removeIf(k -> k >= ghostPoints.size());
        }

        NVRenderSystem.end();
    }

    private static double getTrailSpread(GhostPoint gp) {
        if (!gp.trailFilled && gp.trailIndex < 6) return 0;

        int oldest = gp.trailFilled ? gp.trailIndex : 0;
        int newest = (gp.trailIndex - 1 + GhostPoint.TRAIL_LENGTH) % GhostPoint.TRAIL_LENGTH;

        double dx = gp.trailX[newest] - gp.trailX[oldest];
        double dy = gp.trailY[newest] - gp.trailY[oldest];
        double dz = gp.trailZ[newest] - gp.trailZ[oldest];

        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static boolean isVisible(MinecraftClient mc, Vec3d cameraPos, Vec3d targetPos) {
        if (mc.world == null || mc.player == null) return false;
        double distSq = cameraPos.squaredDistanceTo(targetPos);
        if (distSq < 25.0) return true;

        return mc.world.raycast(new RaycastContext(
                cameraPos, targetPos,
                RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE,
                mc.player
        )).getType() == HitResult.Type.MISS;
    }

    private static int applyAlpha(int color, float alpha) {
        int a = (int) (((color >> 24) & 0xFF) * alpha);
        return (a << 24) | (color & 0x00FFFFFF);
    }
}