package fun.nightvisuals.render.effects.predictions;

import fun.nightvisuals.module.render.NoRender;
import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.visuals.Predictions;
import fun.nightvisuals.optimization.CollectionCleanup;
import fun.nightvisuals.optimization.PredictionsTrailOptimization;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.render.core.NVRenderSystem;
import fun.nightvisuals.render.effects.targetesp.TargetAuraRenderer;
import fun.nightvisuals.render.shapes.GlyphShapeRenderer;
import fun.nightvisuals.render.shapes.VolumetricShapeRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.Fog;
import org.joml.Quaternionf;

import java.awt.Color;
import java.util.*;

public final class PredictionsRenderer {
    private PredictionsRenderer() {}

    private static final MatrixStack MS = new MatrixStack();

    private static final float[] COLOR_BUF = new float[3];

    private static final long TRAIL_START_DELAY_MS       = 180L;
    private static final long GHOST_TRAIL_LIFETIME_MS    = 1400L;
    private static final long GHOST_FADE_OUT_MS          = 320L;
    private static final long PROJECTILE_TRACK_GRACE_MS  = 500L;
    private static final double STUCK_VELOCITY_THRESHOLD_SQ = 0.001 * 0.001;
    private static final long STUCK_CHECK_MIN_AGE_MS     = 300L;
    private static final int GHOST_ORBIT_COUNT           = 3;
    private static final double GHOST_MIN_DIRECTION_SQ   = 1.0E-6;

    private static final Map<UUID, PredictionsProjectileState> projStates = new HashMap<>();
    private static final List<ProjParticle> particles   = new ArrayList<>();
    private static final Set<UUID> myProjectiles        = new HashSet<>();
    private static final Set<UUID> knownProjectiles     = new HashSet<>();
    private static final Set<UUID> stuckProjectiles     = new HashSet<>();
    private static final PredictionsTrailOptimization trailOpt = new PredictionsTrailOptimization();

    public static void renderTrails(Predictions module, MinecraftClient mc,
                                    float tickDelta, boolean isFirstPerson) {
        trailOpt.collectProjectiles(mc.world.getEntities(), module::isSupportedProjectile);
        Set<UUID> moving = trailOpt.movingProjectiles();
        List<ProjectileEntity> active = trailOpt.activeProjectiles();
        Set<UUID> activeUids = new HashSet<>(active.size());
        for (ProjectileEntity projectile : active) {
            activeUids.add(projectile.getUuid());
        }

        Camera  camera     = mc.gameRenderer.getCamera();
        Vec3d   camPos     = camera.getPos();
        Vec3d   eyePos     = mc.player.getCameraPosVec(tickDelta);
        Vec3d   lookVec    = mc.player.getRotationVec(tickDelta).normalize();
        Vec3d   releasePos = isFirstPerson ? eyePos.add(lookVec.multiply(0.35)) : eyePos;
        long    now        = System.currentTimeMillis();

        boolean ghosts          = module.trailStyle.getMode().equals("Призраки");
        float   lengthScale     = module.trailLength.getFloat();
        float   ghostLengthScale = 0.90f + lengthScale * 0.55f;
        long    particleLifetime = ghosts
                ? (long)(GHOST_TRAIL_LIFETIME_MS * ghostLengthScale)
                : (long)(1500L * lengthScale);
        int     ghostCapacity   = Math.max(30, Math.round(60f + lengthScale * 50f));

        stuckProjectiles.removeIf(uid -> !moving.contains(uid));

        for (ProjectileEntity proj : active) {
            UUID uid = proj.getUuid();
            if (!stuckProjectiles.contains(uid) && myProjectiles.contains(uid)
                    && isStuck(proj, projStates.get(uid), now)) {
                removeProjectile(uid);
            }
        }
        moving.removeAll(stuckProjectiles);

        for (ProjectileEntity proj : active) {
            UUID uid = proj.getUuid();
            if (!moving.contains(uid)) continue;

            Entity owner = proj.getOwner();
            if (owner != null) {
                if (owner.getUuid().equals(mc.player.getUuid())) {
                    myProjectiles.add(uid);
                    PredictionsProjectileState state = projStates.computeIfAbsent(uid, k -> new PredictionsProjectileState(now));
                    state.lastSeenTime = now;
                }
                continue;
            }

            if (!knownProjectiles.contains(uid)) {
                Vec3d pos      = proj.getPos();
                Vec3d vel      = proj.getVelocity();
                Vec3d predicted = vel.lengthSquared() > 0.0001
                        ? pos.subtract(vel.normalize().multiply(isFirstPerson ? 0.9 : 1.25))
                        : pos;

                boolean nearRelease = predicted.distanceTo(releasePos) < (isFirstPerson ? 1.35 : 1.6);
                boolean nearEye     = pos.distanceTo(eyePos) < (isFirstPerson ? 2.2 : 2.8);
                boolean fromView    = vel.lengthSquared() < 0.0001 || vel.normalize().dotProduct(lookVec) > 0.35;
                if ((nearRelease || nearEye) && fromView) {
                    myProjectiles.add(uid);
                    PredictionsProjectileState state = projStates.computeIfAbsent(uid, k -> new PredictionsProjectileState(now));
                    state.lastSeenTime = now;
                }
            }
        }

        for (UUID uid : myProjectiles) {
            PredictionsProjectileState state = projStates.get(uid);
            if (state != null && activeUids.contains(uid)) {
                state.lastSeenTime = now;
            }
        }

        knownProjectiles.clear();
        knownProjectiles.addAll(moving);

        if (ghosts) {
            for (UUID uid : new ArrayList<>(projStates.keySet())) {
                PredictionsProjectileState state = projStates.get(uid);
                if (state != null && (now - state.lastSeenTime) >= PROJECTILE_TRACK_GRACE_MS) {
                    state.startFade(now);
                }
            }
            projStates.entrySet().removeIf(e -> {
                PredictionsProjectileState s = e.getValue();
                return s.isFading() && (now - s.ghostFadeStartTime) >= GHOST_FADE_OUT_MS;
            });
            particles.clear();
        } else {
            myProjectiles.removeIf(uid -> {
                PredictionsProjectileState state = projStates.get(uid);
                return state == null || (now - state.lastSeenTime) >= PROJECTILE_TRACK_GRACE_MS;
            });
            projStates.entrySet().removeIf(e -> !myProjectiles.contains(e.getKey())
                    && (now - e.getValue().lastSeenTime) >= PROJECTILE_TRACK_GRACE_MS);
            CollectionCleanup.removeIf(particles,
                    p -> (now - p.startTime) > particleLifetime);
        }

        for (ProjectileEntity proj : active) {
            UUID uid = proj.getUuid();
            if (!myProjectiles.contains(uid)) continue;
            if (stuckProjectiles.contains(uid)) continue;

            PredictionsProjectileState state = projStates.get(uid);
            if (state == null) continue;

            Vec3d curPos = new Vec3d(
                    MathHelper.lerp(tickDelta, proj.prevX, proj.getX()),
                    MathHelper.lerp(tickDelta, proj.prevY, proj.getY()) + proj.getHeight() / 2.0,
                    MathHelper.lerp(tickDelta, proj.prevZ, proj.getZ())
            );

            if (now - state.birthTime < TRAIL_START_DELAY_MS) {
                state.lastParticlePos = curPos;
                continue;
            }

            Vec3d lastPos = state.lastParticlePos;

            if (ghosts) {
                state.lastSeenTime = now;
                state.ghostLastHead  = curPos;
                state.ghostFadeStartTime = -1L;
                if (state.ghostTrail == null || state.ghostTrail.capacity() != ghostCapacity) {
                    state.ghostTrail = new GhostTrailData(ghostCapacity);
                }
                if (lastPos == null || lastPos.distanceTo(curPos) > 0.01) {
                    state.ghostTrail.append(curPos.x, curPos.y, curPos.z);
                }
                state.lastParticlePos = curPos;
                continue;
            }

            if (lastPos == null) {
                state.lastParticlePos = curPos;
                continue;
            }

            double dist = lastPos.distanceTo(curPos);
            double gap = module.particleGap.getFloat();
            if (dist >= gap) {
                state.lastSeenTime = now;
                int count = Math.max(1, (int) Math.ceil(dist / gap));
                for (int i = 1; i <= count; i++) {
                    double f = (double) i / count;
                    particles.add(new ProjParticle(
                            MathHelper.lerp(f, lastPos.x, curPos.x),
                            MathHelper.lerp(f, lastPos.y, curPos.y),
                            MathHelper.lerp(f, lastPos.z, curPos.z),
                            uid, now, 0f
                    ));
                }
                state.lastParticlePos = curPos;
            }
        }

        if (!ghosts && particles.isEmpty()) return;

        String style = module.trailStyle.getMode();
        Color  startJava = module.color.getJavaColor();
        Color  endJava   = module.useGradient.get() ? module.color2.getJavaColor() : startJava;

        if (ghosts) {
            boolean dark = (startJava.getRed() + startJava.getGreen() + startJava.getBlue()) <= 50
                    || (endJava.getRed() + endJava.getGreen() + endJava.getBlue()) <= 50;
            NVRenderSystem.begin3DGhost(dark
                    ? NVRenderSystem.BlendMode.NORMAL
                    : NVRenderSystem.BlendMode.ADDITIVE);
        } else {
            NVRenderSystem.begin3D(NVRenderSystem.BlendMode.NORMAL);
        }
        RenderSystem.enableDepthTest();
        Tessellator tess = Tessellator.getInstance();

        if (ghosts) {
            int startColor = startJava.getRGB() | 0xFF000000;
            int endColor   = endJava.getRGB()   | 0xFF000000;

            List<Map.Entry<UUID, PredictionsProjectileState>> toRender = new ArrayList<>(projStates.entrySet());
            toRender.sort(Comparator.comparingDouble(e -> {
                Vec3d h = e.getValue().ghostLastHead;
                return h == null ? Double.MAX_VALUE : h.squaredDistanceTo(camPos);
            }));

            for (Map.Entry<UUID, PredictionsProjectileState> entry : toRender) {
                PredictionsProjectileState state = entry.getValue();
                if (state.ghostTrail == null || state.ghostTrail.size() < 2) continue;
                if (state.ghostLastHead == null) continue;

                Vec3d head = state.ghostLastHead;
                float[] ghostPoints = TargetAuraRenderer.generateTrailPoints(
                        state.ghostTrail.x, state.ghostTrail.y, state.ghostTrail.z,
                        state.ghostTrail.index, state.ghostTrail.filled,
                        head.x, head.y, head.z
                );
                if (ghostPoints.length < 8) continue;

                float alphaScale = resolveGhostFadeAlpha(state, now);
                int fadedStart = applyAlphaScale(startColor, alphaScale);
                int fadedEnd = applyAlphaScale(endColor, alphaScale);
                renderPredictionGhosts(module, camPos, ghostPoints, fadedStart, fadedEnd, now);
            }
        } else {
            Quaternionf camRot = camera.getRotation();
            float r0 = startJava.getRed()   / 255f, g0 = startJava.getGreen() / 255f, b0 = startJava.getBlue() / 255f;
            float r1 = endJava.getRed()     / 255f, g1 = endJava.getGreen()   / 255f, b1 = endJava.getBlue()   / 255f;

            for (ProjParticle p : particles) {
                if (now < p.spawnTime) continue;

                long  age      = now - p.startTime;
                float progress = Math.min(1.0f, age / (float) particleLifetime);
                float fade     = 1.0f - progress;
                float easedFade = fade * fade * (3.0f - 2.0f * fade);
                float alpha    = easedFade * 0.9f;
                float sz       = 0.35f * module.particleSize.getFloat() * (0.55f + easedFade * 0.45f);
                double moveY   = progress * -0.15;

                float t = p.colorProgress;
                float r = r0 + (r1 - r0) * t;
                float g = g0 + (g1 - g0) * t;
                float b = b0 + (b1 - b0) * t;

                MS.push();
                MS.translate(p.x - camPos.x, (p.y + moveY) - camPos.y, p.z - camPos.z);

                switch (style) {
                    case "Кристаллы" -> {
                        MS.multiply(camRot);
                        MS.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(
                                (now * 0.2f + p.rotation) * MathHelper.DEGREES_PER_RADIAN));
                        VolumetricShapeRenderer.drawFlatCrystal(
                                MS.peek().getPositionMatrix(), sz, r, g, b, alpha, tess);
                    }
                    case "Треугольники" -> {
                        MS.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(
                                (now * 0.3f + p.rotation) * MathHelper.DEGREES_PER_RADIAN));
                        MS.multiply(RotationAxis.POSITIVE_X.rotationDegrees(
                                now * 0.2f * MathHelper.DEGREES_PER_RADIAN));
                        VolumetricShapeRenderer.drawTriangle3D(
                                MS.peek().getPositionMatrix(), sz * 0.8f, r, g, b, alpha, tess);
                    }
                    case "Снежный" -> {
                        MS.multiply(camRot);
                        MS.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(
                                ((now * 0.08f + p.rotation * 2.5f) % 360) * MathHelper.DEGREES_PER_RADIAN));
                        GlyphShapeRenderer.drawSnowflake(
                                MS.peek().getPositionMatrix(), sz * 1.1f, r, g, b, alpha, tess);
                    }
                }
                MS.pop();
            }
        }

        NVRenderSystem.end();
        restoreNoRenderFog(module);
    }

    private static void renderPredictionGhosts(Predictions module, Vec3d camPos,
                                               float[] basePoints, int startColor, int endColor, long now) {
        float size = module.particleSize.getFloat();
        float length = module.trailLength.getFloat();
        float orbitRadius = 0.034f + size * 0.09f;
        float waveRadius = 0.010f + size * 0.022f + length * 0.003f;
        float bodyWidth = 0.12f + size * 0.18f;
        float time = now * 0.0048f;

        for (int orbit = 0; orbit < GHOST_ORBIT_COUNT; orbit++) {
            float[] orbitPoints = buildGhostOrbitPoints(basePoints, orbit, GHOST_ORBIT_COUNT, time, orbitRadius, waveRadius);
            if (orbitPoints.length < 8) {
                continue;
            }

            TargetAuraRenderer.renderGhostFromPointsUniformNoDepth(
                    camPos, orbitPoints,
                    size * 0.92f, bodyWidth,
                    startColor, endColor
            );
        }
    }

    private static float[] buildGhostOrbitPoints(float[] basePoints, int orbitIndex, int orbitCount,
                                                 float time, float orbitRadius, float waveRadius) {
        float[] orbitPoints = new float[basePoints.length];
        float phaseOffset = (float) (orbitIndex * (Math.PI * 2.0 / orbitCount));

        for (int i = 0; i < basePoints.length; i += 4) {
            int prevIndex = Math.max(0, i - 4);
            int nextIndex = Math.min(basePoints.length - 4, i + 4);

            Vec3d point = new Vec3d(basePoints[i], basePoints[i + 1], basePoints[i + 2]);
            Vec3d prev = new Vec3d(basePoints[prevIndex], basePoints[prevIndex + 1], basePoints[prevIndex + 2]);
            Vec3d next = new Vec3d(basePoints[nextIndex], basePoints[nextIndex + 1], basePoints[nextIndex + 2]);

            Vec3d tangent = next.subtract(prev);
            if (tangent.lengthSquared() < GHOST_MIN_DIRECTION_SQ) {
                tangent = new Vec3d(0.0, 1.0, 0.0);
            } else {
                tangent = tangent.normalize();
            }

            Vec3d anchor = Math.abs(tangent.y) > 0.92 ? new Vec3d(1.0, 0.0, 0.0) : new Vec3d(0.0, 1.0, 0.0);
            Vec3d side = tangent.crossProduct(anchor);
            if (side.lengthSquared() < GHOST_MIN_DIRECTION_SQ) {
                side = tangent.crossProduct(new Vec3d(0.0, 0.0, 1.0));
            }
            side = side.normalize();
            Vec3d up = side.crossProduct(tangent).normalize();

            float progress = basePoints[i + 3];
            float headWeight = 1.0f - progress;
            float easedHeadWeight = headWeight * headWeight * (3.0f - 2.0f * headWeight);
            float swirl = time - progress * 5.1f + phaseOffset;
            float radius = orbitRadius * (0.42f + easedHeadWeight * 0.34f);
            float wave = waveRadius * (0.45f + easedHeadWeight * 0.55f)
                    * (float) Math.sin(swirl * 1.55f + progress * 4.4f);
            float stretch = 0.84f + 0.10f * easedHeadWeight
                    + 0.08f * (float) Math.cos(swirl + progress * 3.2f);
            double offsetX = side.x * (Math.cos(swirl) * radius) + up.x * (Math.sin(swirl) * (radius * stretch + wave));
            double offsetY = side.y * (Math.cos(swirl) * radius) + up.y * (Math.sin(swirl) * (radius * stretch + wave));
            double offsetZ = side.z * (Math.cos(swirl) * radius) + up.z * (Math.sin(swirl) * (radius * stretch + wave));

            orbitPoints[i] = (float) (point.x + offsetX);
            orbitPoints[i + 1] = (float) (point.y + offsetY);
            orbitPoints[i + 2] = (float) (point.z + offsetZ);
            orbitPoints[i + 3] = progress;
        }

        return orbitPoints;
    }

    private static boolean isStuck(ProjectileEntity proj,
                                   PredictionsProjectileState state, long now) {
        if (state == null) return false;
        if (now - state.birthTime < STUCK_CHECK_MIN_AGE_MS) return false;
        Vec3d vel = proj.getVelocity();
        if (vel.lengthSquared() < STUCK_VELOCITY_THRESHOLD_SQ) return true;
        if (proj instanceof PersistentProjectileEntity) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (now - state.birthTime > 500L && Math.abs(vel.y) < 0.01
                    && mc.player != null
                    && proj.getPos().distanceTo(mc.player.getPos()) < 2.0) {
                return true;
            }
        }
        return false;
    }

    private static void removeProjectile(UUID uid) {
        myProjectiles.remove(uid);
        projStates.remove(uid);
        stuckProjectiles.add(uid);
    }

    private static float resolveGhostFadeAlpha(PredictionsProjectileState state, long now) {
        if (!state.isFading()) return 1.0f;
        float progress = Math.min(1.0f, (now - state.ghostFadeStartTime) / (float) GHOST_FADE_OUT_MS);
        float inv = 1.0f - progress;
        return inv * inv * (3.0f - 2.0f * inv);
    }

    private static int applyAlphaScale(int color, float alphaScale) {
        int alpha       = (color >>> 24) & 0xFF;
        int scaledAlpha = Math.max(0, Math.min(255, Math.round(alpha * alphaScale)));
        return (color & 0x00FFFFFF) | (scaledAlpha << 24);
    }

    private static void restoreNoRenderFog(Predictions module) {
        NoRender noRender = ModuleManager.getModule(NoRender.class);
        if (noRender != null && noRender.isEnabled()
                && NoRender.fog.get() && ConfigFetcher.getBool("noRender")) {
            RenderSystem.setShaderFog(Fog.DUMMY);
        }
    }
}
