package fun.nightvisuals.render.effects.targetesp;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.module.visuals.TargetESP;
import fun.nightvisuals.render.core.NVRenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import fun.nightvisuals.utils.EntityUtils;
import org.lwjgl.opengl.GL11;

import java.awt.Color;
import java.util.Optional;

public final class TargetESPRenderer {
    private TargetESPRenderer() {}

    private static final float TARGET_DETECTION_BONUS = 0.5f;
    private static final float TARGET_BOX_EXPAND      = 0.3f;
    private static final Identifier MARKER_TEX =
            Identifier.of("nightvisuals", "textures/marker.png");

    private static final MatrixStack STACK = new MatrixStack();

    private static double smoothX, smoothY, smoothZ;
    private static int lastTargetId = -1;
    private static boolean hasSmoothedPos = false;
    private static final float SMOOTH_FACTOR = 0.4f;
    private static final double MAX_JUMP_DIST_SQ = 9.0;

    private static float stableTime = 0f;
    private static long lastFrameNano = 0L;
    private static final float MAX_DELTA_SEC = 0.05f;

    public static void render(TargetESP module, MatrixStack matrices, float partialTicks) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;

        long now = System.nanoTime();
        if (lastFrameNano == 0L) lastFrameNano = now;
        float deltaSec = Math.min((now - lastFrameNano) / 1_000_000_000f, MAX_DELTA_SEC);
        lastFrameNano = now;
        stableTime += deltaSec * module.speed.getFloat();

        LivingEntity target = getLookTarget(module, mc);
        if (target == null) {
            module.tickTwistDecay(partialTicks);
            module.currentTarget = null;
            hasSmoothedPos = false;
            return;
        }
        module.currentTarget = target;

        Vec3d cam = mc.gameRenderer.getCamera().getPos();

        double rawX = MathHelper.lerp(partialTicks, target.prevX, target.getX());
        double rawY = MathHelper.lerp(partialTicks, target.prevY, target.getY());
        double rawZ = MathHelper.lerp(partialTicks, target.prevZ, target.getZ());

        if (!hasSmoothedPos || target.getId() != lastTargetId) {
            smoothX = rawX;
            smoothY = rawY;
            smoothZ = rawZ;
            lastTargetId = target.getId();
            hasSmoothedPos = true;
        } else {
            double dx = rawX - smoothX;
            double dy = rawY - smoothY;
            double dz = rawZ - smoothZ;
            double distSq = dx * dx + dy * dy + dz * dz;

            if (distSq > MAX_JUMP_DIST_SQ) {
                smoothX = rawX;
                smoothY = rawY;
                smoothZ = rawZ;
            } else {
                smoothX += dx * SMOOTH_FACTOR;
                smoothY += dy * SMOOTH_FACTOR;
                smoothZ += dz * SMOOTH_FACTOR;
            }
        }

        double x = smoothX;
        double y = smoothY;
        double z = smoothZ;

        float time = stableTime;

        boolean grad = module.useGradient.get();
        Color   c1   = grad ? module.colorStart.getJavaColor() : module.singleColor.getJavaColor();
        Color   c2   = grad ? module.colorEnd.getJavaColor()   : c1;

        int rgb1 = c1.getRGB() | 0xFF000000;
        int rgb2 = c2.getRGB() | 0xFF000000;

        boolean dark = (c1.getRed() + c1.getGreen() + c1.getBlue()) <= 50
                || (c2.getRed() + c2.getGreen() + c2.getBlue()) <= 50;
        NVRenderSystem.BlendMode blend = dark
                ? NVRenderSystem.BlendMode.NORMAL
                : NVRenderSystem.BlendMode.ADDITIVE;

        String currentMode = module.mode.getMode().toLowerCase();
        MatrixStack stack = matrices != null ? matrices : STACK;

        NVRenderSystem.begin3D(blend);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.depthMask(false);

        try {
            renderMode(module, stack, cam, target, x, y, z,
                    time, partialTicks, c1, c2, rgb1, rgb2, currentMode);
        } finally {
            RenderSystem.depthMask(true);
            NVRenderSystem.end();
        }
    }

    private static void renderMode(TargetESP module, MatrixStack stack, Vec3d cam,
                                   LivingEntity target, double x, double y, double z,
                                   float time, float partialTicks,
                                   Color c1, Color c2, int rgb1, int rgb2,
                                   String mode) {
        double h  = target.getHeight();
        double w  = target.getWidth();
        double midY   = y + h * 0.5;
        double centerY = y + h / 2.0;

        switch (mode) {
            case "призраки" -> {
                if (!isPointVisible(cam, new Vec3d(x, centerY, z), target)) break;
                int amount = Math.round(module.count.getFloat());
                for (int i = 0; i < amount; i++) {
                    TargetAuraRenderer.renderGhostOrbit(
                            stack, cam, x, centerY, z, w, h, time,
                            i, amount, module.radius.getFloat(),
                            module.length.getFloat(), module.ghostSize.getFloat(),
                            rgb1, rgb2, module.speed.getFloat());
                }
            }
            case "трейлы" -> {
                if (!isPointVisible(cam, new Vec3d(x, midY, z), target)) break;
                TargetAuraRenderer.renderTrailOrbit(
                        stack.peek().getPositionMatrix(), cam,
                        x, midY, z, w, h, time,
                        Math.round(module.count.getFloat()),
                        module.radius.getFloat(), module.length.getFloat(),
                        module.ghostSize.getFloat(), rgb1, rgb2);
            }
            case "круг" -> {
                double moveY = y + h / 2.0 + Math.sin(time * 1.5) * (h / 2.0);
                if (!isPointVisible(cam, new Vec3d(x, moveY, z), target)) break;
                TargetAuraRenderer.renderPulseRing(cam, x, moveY, z, module.radius.getFloat(), rgb1, rgb2);
            }
            case "маркер" -> {
                if (!isPointVisible(cam, new Vec3d(x, midY, z), target)) break;
                float pulse = (float)(Math.sin(time * 2) * 0.5 + 0.5);
                Color mc_ = interpolate(c1, c2, pulse);
                int markerColor = mc_.getRGB() | 0xFF000000;
                TargetAuraRenderer.renderBillboardMarker(stack, cam, x, midY, z, MARKER_TEX, markerColor,
                    module.markerSize.getFloat());
            }
        }
    }

    private static Color interpolate(Color c1, Color c2, float p) {
        float t = Math.max(0f, Math.min(1f, p));
        int r = (int) (c1.getRed() * (1f - t) + c2.getRed() * t);
        int g = (int) (c1.getGreen() * (1f - t) + c2.getGreen() * t);
        int b = (int) (c1.getBlue() * (1f - t) + c2.getBlue() * t);
        return new Color(r, g, b);
    }

    public static LivingEntity getLookTarget(TargetESP module, MinecraftClient mc) {
        Vec3d eye  = mc.player.getCameraPosVec(1f);
        Vec3d look = mc.player.getRotationVec(1f);

        float effDist = module.maxDist.getFloat() + TARGET_DETECTION_BONUS;
        Vec3d trace   = eye.add(look.multiply(effDist));

        LivingEntity best = null;
        double closest    = effDist;

        for (Entity ent : mc.world.getEntities()) {
            if (!(ent instanceof LivingEntity living)) continue;
            if (module.onlyPlayers.get()
                    && !(ent instanceof PlayerEntity)
                    && !(ent instanceof ArmorStandEntity)) continue;
            if (!EntityUtils.isValidTarget(living, true, true)) continue;

            Box box = ent.getBoundingBox().expand(TARGET_BOX_EXPAND);
            Optional<Vec3d> hit = box.raycast(eye, trace);
            if (hit.isEmpty()) continue;

            double dist = eye.distanceTo(hit.get());
            if (dist < closest) { closest = dist; best = living; }
        }
        return best;
    }

    public static boolean isPointVisible(Vec3d cam, Vec3d pos, LivingEntity target) {
        if (MinecraftClient.getInstance().world == null) return true;
        MinecraftClient mc = MinecraftClient.getInstance();

        Vec3d dir  = pos.subtract(cam);
        double len = dir.length();
        if (len < 2.5 || len <= 0.0001) return true;

        Vec3d start = cam.add(dir.normalize().multiply(0.15));
        BlockHitResult hit = mc.world.raycast(new RaycastContext(
                start, pos,
                RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE,
                mc.player));

        if (hit.getType() != HitResult.Type.MISS
                && hit.getPos().squaredDistanceTo(pos) > 0.08) return false;

        double distSq = cam.squaredDistanceTo(pos);
        for (PlayerEntity player : mc.world.getPlayers()) {
            if (player == null || player == target) continue;
            Box box = player.getBoundingBox().expand(0.12);
            if (player == mc.player) continue;
            Optional<Vec3d> ph = box.raycast(cam, pos);
            if (ph.isPresent() && cam.squaredDistanceTo(ph.get()) + 0.01 < distSq) return false;
        }
        return true;
    }
}