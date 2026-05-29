package fun.nightvisuals.render.effects.hitparticles;

import fun.nightvisuals.render.effects.WorldRenderPipeline;
import fun.nightvisuals.render.shader.ParticleShaderRenderer;
import fun.nightvisuals.render.shapes.GlyphShapeRenderer;
import fun.nightvisuals.render.shapes.SoftCircleRenderer;
import fun.nightvisuals.render.effects.trails.TrailShape;
import fun.nightvisuals.render.effects.trails.TrailShapeDrawer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.awt.Color;
import java.util.List;
import java.util.Optional;

public final class HitParticleRenderer {
    private HitParticleRenderer() {}

    private static final MatrixStack FALLBACK_MS = new MatrixStack();
    private static final Quaternionf ROT_Z       = new Quaternionf();

    public static void render(IHitParticleConfig module, List<HitParticleState> particles,
                              MatrixStack matrices, float tickDelta) {
        if (particles.isEmpty()) return;

        MinecraftClient mc      = MinecraftClient.getInstance();
        long            now     = System.currentTimeMillis();
        Vec3d           camPos  = mc.gameRenderer.getCamera().getPos();

        float   sizeValue = module.getSize();
        float   lifeMs    = module.getLifeTime();
        boolean grad      = module.isGradient();
        Color   startCol  = module.getColorStart();
        Color   endCol    = module.getColorEnd();
        Color   flatCol   = module.getSingleColor();

        HitParticleShape shapeEnum = HitParticleShape.fromKey(module.getShape());

        if (tryShader(particles, now, tickDelta, camPos,
                sizeValue, lifeMs, grad, startCol, endCol, flatCol, shapeEnum)) {
            return;
        }

        Quaternionf camRot = mc.getEntityRenderDispatcher().getRotation();
        MatrixStack ms     = matrices != null ? matrices : FALLBACK_MS;
        boolean dark = isDark(startCol, endCol, flatCol);
        WorldRenderPipeline.begin3D(dark);
        Tessellator tess = Tessellator.getInstance();

        float sr = startCol.getRed() / 255f, sg = startCol.getGreen() / 255f, sb = startCol.getBlue() / 255f;
        float er = endCol.getRed()   / 255f, eg = endCol.getGreen()   / 255f, eb = endCol.getBlue()   / 255f;
        float fr = flatCol.getRed()  / 255f, fg = flatCol.getGreen()  / 255f, fb = flatCol.getBlue()  / 255f;

        for (HitParticleState p : particles) {
            long  age      = now - p.startTime;
            float progress = MathHelper.clamp(age / lifeMs, 0f, 1f);
            float alpha    = 1f - progress;

            float r, g, b;
            if (grad) {
                r = MathHelper.clamp(sr + (er - sr) * progress, 0f, 1f);
                g = MathHelper.clamp(sg + (eg - sg) * progress, 0f, 1f);
                b = MathHelper.clamp(sb + (eb - sb) * progress, 0f, 1f);
            } else {
                r = fr; g = fg; b = fb;
            }

            double rx, ry, rz;
            if (p.attachedEntityId >= 0 && mc.world != null) {
                Entity ent = mc.world.getEntityById(p.attachedEntityId);
                if (ent != null && ent.isAlive()) {
                    Vec3d lp = ent.getLerpedPos(tickDelta);
                    double eh = ent.getBoundingBox().maxY - ent.getBoundingBox().minY;
                    double cx = lp.x, cy = lp.y + eh / 2, cz = lp.z;
                    double pox = p.offsetX - p.motionX, poy = p.offsetY - p.motionY, poz = p.offsetZ - p.motionZ;
                    rx = cx + pox + (p.offsetX - pox) * tickDelta;
                    ry = cy + poy + (p.offsetY - poy) * tickDelta;
                    rz = cz + poz + (p.offsetZ - poz) * tickDelta;
                } else {
                    p.attachedEntityId = -1;
                    rx = MathHelper.lerp(tickDelta, p.prevX, p.x);
                    ry = MathHelper.lerp(tickDelta, p.prevY, p.y);
                    rz = MathHelper.lerp(tickDelta, p.prevZ, p.z);
                }
            } else {
                rx = MathHelper.lerp(tickDelta, p.prevX, p.x);
                ry = MathHelper.lerp(tickDelta, p.prevY, p.y);
                rz = MathHelper.lerp(tickDelta, p.prevZ, p.z);
            }

            Vec3d rpos = new Vec3d(rx, ry, rz);
            if (!isVisible(mc, camPos, rpos, p)) continue;

            ms.push();
            ms.translate(rx - camPos.x, ry - camPos.y, rz - camPos.z);
            ms.multiply(camRot);

            float delta2 = ((((p.rotation - p.prevRotation) % 360f) + 540f) % 360f) - 180f;
            float rot    = p.prevRotation + delta2 * tickDelta;
            ROT_Z.identity().rotationZ(rot * MathHelper.RADIANS_PER_DEGREE);
            ms.multiply(ROT_Z);

            if (shapeEnum.usesCenterGlow()) {
                drawCenterGlow(ms.peek().getPositionMatrix(), shapeEnum, sizeValue, r, g, b, alpha, tess);
            }
            drawShape(ms.peek().getPositionMatrix(), shapeEnum, sizeValue, r, g, b, alpha, tess);
            ms.pop();
        }
        WorldRenderPipeline.end();
    }

    private static boolean tryShader(List<HitParticleState> particles,
                                     long now, float tickDelta, Vec3d camPos,
                                     float sizeValue, float lifeMs, boolean grad,
                                     Color startCol, Color endCol, Color flatCol,
                                     HitParticleShape shapeEnum) {
        int cap = Math.min(particles.size(), 512);
        if (cap == 0) return false;

        float[] batch = new float[cap * 9];
        int count = 0;

        float sr = startCol.getRed() / 255f, sg = startCol.getGreen() / 255f, sb = startCol.getBlue() / 255f;
        float er = endCol.getRed()   / 255f, eg = endCol.getGreen()   / 255f, eb = endCol.getBlue()   / 255f;
        float fr = flatCol.getRed()  / 255f, fg = flatCol.getGreen()  / 255f, fb = flatCol.getBlue()  / 255f;

        for (HitParticleState p : particles) {
            if (count >= cap) break;
            float progress = MathHelper.clamp((now - p.startTime) / lifeMs, 0f, 1f);
            float alpha    = 1f - progress;

            float r, g, b;
            if (grad) {
                r = MathHelper.clamp(sr + (er - sr) * progress, 0f, 1f);
                g = MathHelper.clamp(sg + (eg - sg) * progress, 0f, 1f);
                b = MathHelper.clamp(sb + (eb - sb) * progress, 0f, 1f);
            } else { r = fr; g = fg; b = fb; }

            float rx  = (float) MathHelper.lerp(tickDelta, p.prevX, p.x);
            float ry  = (float) MathHelper.lerp(tickDelta, p.prevY, p.y);
            float rz  = (float) MathHelper.lerp(tickDelta, p.prevZ, p.z);
            float rot = p.prevRotation + (p.rotation - p.prevRotation) * tickDelta;

            int base = count * 9;
            batch[base]     = rx;
            batch[base + 1] = ry;
            batch[base + 2] = rz;
            batch[base + 3] = shapeEnum.shaderSizeMul * sizeValue;
            batch[base + 4] = rot;
            batch[base + 5] = r;
            batch[base + 6] = g;
            batch[base + 7] = b;
            batch[base + 8] = alpha;
            count++;
        }

        if (count == 0) return false;
        boolean dark = isDark(startCol, endCol, flatCol);
        return ParticleShaderRenderer.renderBatch(
                camPos, batch, count,
                shapeEnum.shaderId, shapeEnum.sphereLighting, dark, shapeEnum.glow);
    }

    private static void drawShape(Matrix4f m, HitParticleShape sh, float size,
                                  float r, float g, float b, float a, Tessellator tess) {
        switch (sh) {
            case CIRCLE    -> drawNeonRing(m, size, r, g, b, a, tess);
            case SQUARE    -> drawSquare(m, size, r, g, b, a, tess);
            case HEART     -> GlyphShapeRenderer.drawHeart(m, size, r, g, b, a, tess);
            case STAR      -> GlyphShapeRenderer.drawStar(m, size, r, g, b, a, tess);
            case DOLLAR    -> GlyphShapeRenderer.drawDollar(m, size, r, g, b, a, tess);
            case LIGHTNING -> GlyphShapeRenderer.drawLightning(m, size, r, g, b, a, tess);
            case CUBE      -> TrailShapeDrawer.draw(m, tess, TrailShape.CUBE, size, r, g, b, a);
            case DIAMOND   -> TrailShapeDrawer.draw(m, tess, TrailShape.DIAMOND, size, r, g, b, a);
            case SNOWFLAKE -> GlyphShapeRenderer.drawSnowflake(m, size, r, g, b, a, tess);
            case SPIRAL    -> TrailShapeDrawer.draw(m, tess, TrailShape.SPIRAL, size, r, g, b, a);
            case CROSS     -> TrailShapeDrawer.draw(m, tess, TrailShape.CROSS, size, r, g, b, a);
        }
    }

    private static void drawCenterGlow(Matrix4f m, HitParticleShape sh, float size,
                                       float r, float g, float b, float a, Tessellator tess) {
        float gs = sh.centerGlowSize(size);
        SoftCircleRenderer.draw(m, gs * 1.55f, gs * 1.55f, r, g, b, sh.centerOuterAlpha(a), 0f, 20, tess);
        SoftCircleRenderer.draw(m, gs,         gs,         r, g, b, sh.centerCoreAlpha(a),  0f, 18, tess);
    }

    private static void drawSquare(Matrix4f m, float s, float r, float g, float b, float a, Tessellator tess) {
        BufferBuilder buf = tess.begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
        buf.vertex(m, -s, -s, 0).color(r, g, b, a);
        buf.vertex(m,  s, -s, 0).color(r, g, b, a);
        buf.vertex(m,  s,  s, 0).color(r, g, b, a);
        buf.vertex(m, -s, -s, 0).color(r, g, b, a);
        buf.vertex(m,  s,  s, 0).color(r, g, b, a);
        buf.vertex(m, -s,  s, 0).color(r, g, b, a);
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    private static void drawNeonRing(Matrix4f m, float size, float r, float g, float b, float a, Tessellator tess) {
        int segments = 128;
        BufferBuilder buf = tess.begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        buf.vertex(m, 0f, 0f, 0f).color(r, g, b, a);
        for (int i = 0; i <= segments; i++) {
            double angle = (i * 2.0 * Math.PI) / segments;
            float x = (float) (Math.cos(angle) * size);
            float y = (float) (Math.sin(angle) * size);
            buf.vertex(m, x, y, 0f).color(r, g, b, a);
        }
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    private static boolean isVisible(MinecraftClient mc, Vec3d cam, Vec3d pos, HitParticleState p) {
        if (mc.world == null) return true;
        Vec3d dir = pos.subtract(cam);
        if (dir.lengthSquared() <= 0.0001) return true;

        Vec3d start = cam.add(dir.normalize().multiply(0.05));
        BlockHitResult hit = mc.world.raycast(new RaycastContext(
                start, pos,
                RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE,
                mc.player));

        if (hit.getType() != HitResult.Type.MISS
                && hit.getPos().squaredDistanceTo(pos) > 0.04) return false;

        double distSq = cam.squaredDistanceTo(pos);
        for (Entity ent : mc.world.getEntities()) {
            if (!(ent instanceof LivingEntity living) || !living.isAlive()) continue;
            if (ent.getId() == p.attachedEntityId) continue;
            if (cam.squaredDistanceTo(ent.getPos()) > distSq + 1.0) continue;

            Box box = ent.getBoundingBox().expand(0.08);
            if (ent == mc.player && box.contains(cam)) continue;

            Optional<Vec3d> h = box.raycast(cam, pos);
            if (h.isPresent() && cam.squaredDistanceTo(h.get()) + 0.0025 < distSq) return false;
        }
        return true;
    }

    private static boolean isDark(Color c1, Color c2, Color flat) {
        return (c1.getRed()   + c1.getGreen()   + c1.getBlue())   <= 50
                || (c2.getRed()   + c2.getGreen()   + c2.getBlue())   <= 50
                || (flat.getRed() + flat.getGreen() + flat.getBlue()) <= 50;
    }
}
