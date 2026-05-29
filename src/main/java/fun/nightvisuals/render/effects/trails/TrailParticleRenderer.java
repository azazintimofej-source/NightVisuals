package fun.nightvisuals.render.effects.trails;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.module.visuals.Trails;
import fun.nightvisuals.render.shader.ParticleShaderRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

import java.awt.Color;
import java.util.*;

public final class TrailParticleRenderer {
    private TrailParticleRenderer() {}

    private static final float[] RGB_BUF = new float[3];

    public static void render(Trails module, List<TrailParticle> particles,
                              MatrixStack ms, Vec3d camPos, long now) {
        List<TrailShape> enabled = module.getEnabledShapes();

        List<TrailShape> shaderShapes = new ArrayList<>();
        List<TrailShape> legacyShapes = new ArrayList<>();
        for (TrailShape s : enabled) {
            (s.legacy ? legacyShapes : shaderShapes).add(s);
        }

        if (!shaderShapes.isEmpty()) {
            renderShader(module, particles, camPos, now, shaderShapes);
        }
        if (!legacyShapes.isEmpty()) {
            beginLegacy();
            Set<TrailShape> legacySet = new HashSet<>(legacyShapes);
            renderLegacy(module, particles, ms, camPos, now, legacySet);
            endLegacy();
        }
    }

    private static void renderShader(Trails module, List<TrailParticle> particles,
                                     Vec3d camPos, long now,
                                     List<TrailShape> targetShapes) {
        boolean grad       = module.useGradient.get();
        boolean neon       = module.pNeon.get();
        int     c1raw      = module.color1.getColor();
        int     c2raw      = module.color2.getColor();
        float   pSize      = module.particleSize.getFloat();
        Color   flatColor  = module.singleColor.getJavaColor();
        Color   startColor = grad ? module.color1.getJavaColor() : flatColor;
        Color   endColor   = grad ? module.color2.getJavaColor() : flatColor;
        boolean normalBlend = hasDarkColor(startColor, endColor);

        for (TrailShape shape : targetShapes) {
            List<float[]> mainBatches  = new ArrayList<>();
            List<float[]> auraBatches  = new ArrayList<>();
            List<float[]> neonBatches  = neon ? new ArrayList<>() : null;
            float[] mainBatch = null, auraBatch = null, neonBatch = null;
            int mainCount = 0, auraCount = 0, neonCount = 0;

            for (TrailParticle p : particles) {
                if (p.shape != shape) continue;
                float age = (now - p.spawnTime) / (float) p.lifetime;
                if (age > 1f) continue;

                float alpha    = (1f - age) * (neon ? 0.95f : 0.85f);
                float scale    = pSize * (1f - age * 0.3f);
                float colRatio = (age + p.colorOffset) % 1.0f;

                fillColor(c1raw, c2raw, colRatio, grad, RGB_BUF);

                float elapsed = (now - p.spawnTime) / 1000f;
                float px  = (float)(p.origin.x + p.velocity.x * elapsed * 60);
                float py  = (float)(p.origin.y + p.velocity.y * elapsed * 60);
                float pz  = (float)(p.origin.z + p.velocity.z * elapsed * 60);
                float rot = p.initialRotation + p.rotationSpeed * elapsed * 60;

                if (shape.auraAlpha > 0f) {
                    if (auraCount % 512 == 0) { auraBatch = new float[512 * 9]; auraBatches.add(auraBatch); }
                    fillBatchSlot(auraBatch, auraCount % 512, px, py, pz,
                            shape.auraSizeMultiplier * scale, rot,
                            RGB_BUF[0], RGB_BUF[1], RGB_BUF[2], alpha * shape.auraAlpha);
                    auraCount++;
                }
                if (neon) {
                    if (neonCount % 512 == 0) { neonBatch = new float[512 * 9]; neonBatches.add(neonBatch); }
                    fillBatchSlot(neonBatch, neonCount % 512, px, py, pz,
                            shape.shaderSizeMultiplier * scale * 1.6f, rot,
                            RGB_BUF[0], RGB_BUF[1], RGB_BUF[2], alpha * 0.25f);
                    neonCount++;
                }
                if (mainCount % 512 == 0) { mainBatch = new float[512 * 9]; mainBatches.add(mainBatch); }
                float nr = neon ? Math.min(1f, RGB_BUF[0] * 1.3f + 0.15f) : RGB_BUF[0];
                float ng = neon ? Math.min(1f, RGB_BUF[1] * 1.3f + 0.15f) : RGB_BUF[1];
                float nb = neon ? Math.min(1f, RGB_BUF[2] * 1.3f + 0.15f) : RGB_BUF[2];
                fillBatchSlot(mainBatch, mainCount % 512, px, py, pz,
                        shape.shaderSizeMultiplier * scale, rot, nr, ng, nb, alpha);
                mainCount++;
            }

            flushBatches(camPos, auraBatches,  auraCount, shape.auraShape,  normalBlend, shape.auraGlow);
            if (neon) flushBatches(camPos, neonBatches, neonCount, shape.shaderShape, normalBlend, shape.glow * 0.85f);
            flushBatches(camPos, mainBatches,  mainCount, shape.shaderShape, normalBlend, shape.glow);
        }
    }

    private static void renderLegacy(Trails module, List<TrailParticle> particles,
                                     MatrixStack ms, Vec3d camPos, long now,
                                     Set<TrailShape> targetShapes) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Quaternionf camRot = mc.getEntityRenderDispatcher().getRotation();
        Tessellator tess = Tessellator.getInstance();
        boolean     neon    = module.pNeon.get();
        boolean     grad    = module.useGradient.get();
        int         c1raw   = module.color1.getColor();
        int         c2raw   = module.color2.getColor();
        float       pSize   = module.particleSize.getFloat();

        Quaternionf rotZ = new Quaternionf();

        for (TrailParticle p : particles) {
            if (!targetShapes.contains(p.shape)) continue;
            float age = (now - p.spawnTime) / (float) p.lifetime;
            if (age > 1f) continue;

            float alpha    = (1f - age) * (neon ? 0.95f : 0.85f);
            float scale    = pSize * (1f - age * 0.3f);
            float colRatio = (age + p.colorOffset) % 1.0f;
            fillColor(c1raw, c2raw, colRatio, grad, RGB_BUF);

            float elapsed = (now - p.spawnTime) / 1000f;
            double px  = p.origin.x + p.velocity.x * elapsed * 60;
            double py  = p.origin.y + p.velocity.y * elapsed * 60;
            double pz  = p.origin.z + p.velocity.z * elapsed * 60;
            float  rot = p.initialRotation + p.rotationSpeed * elapsed * 60;

            if (neon) {
                ms.push();
                ms.translate(px - camPos.x, py - camPos.y, pz - camPos.z);
                ms.multiply(camRot);
                rotZ.identity().rotationZ(rot * MathHelper.RADIANS_PER_DEGREE);
                ms.multiply(rotZ);
                TrailShapeDrawer.draw(ms.peek().getPositionMatrix(), tess, p.shape,
                        scale * 1.6f, RGB_BUF[0], RGB_BUF[1], RGB_BUF[2], alpha * 0.25f);
                ms.pop();
            }

            ms.push();
            ms.translate(px - camPos.x, py - camPos.y, pz - camPos.z);
            ms.multiply(camRot);
            rotZ.identity().rotationZ(rot * MathHelper.RADIANS_PER_DEGREE);
            ms.multiply(rotZ);
            float nr = neon ? Math.min(1f, RGB_BUF[0] * 1.3f + 0.15f) : RGB_BUF[0];
            float ng = neon ? Math.min(1f, RGB_BUF[1] * 1.3f + 0.15f) : RGB_BUF[1];
            float nb = neon ? Math.min(1f, RGB_BUF[2] * 1.3f + 0.15f) : RGB_BUF[2];
            TrailShapeDrawer.draw(ms.peek().getPositionMatrix(), tess, p.shape,
                    scale, nr, ng, nb, alpha);
            ms.pop();
        }
    }

    private static void fillBatchSlot(float[] batch, int slot,
                                      float x, float y, float z,
                                      float size, float rot,
                                      float r, float g, float b, float a) {
        int base = slot * 9;
        batch[base]     = x;   batch[base + 1] = y;   batch[base + 2] = z;
        batch[base + 3] = size; batch[base + 4] = rot;
        batch[base + 5] = r;   batch[base + 6] = g;   batch[base + 7] = b;
        batch[base + 8] = a;
    }

    private static void flushBatches(Vec3d camPos, List<float[]> batches,
                                     int total, int shapeId,
                                     boolean normalBlend, float glow) {
        if (total == 0) return;
        for (int i = 0; i < batches.size(); i++) {
            int count = Math.min(512, total - i * 512);
            ParticleShaderRenderer.renderBatch(camPos, batches.get(i),
                    count, shapeId, false, normalBlend, glow);
        }
    }

    static void fillColor(int c1, int c2, float ratio, boolean gradient, float[] out) {
        if (!gradient) {
            out[0] = (c1 >> 16 & 255) / 255f;
            out[1] = (c1 >>  8 & 255) / 255f;
            out[2] = (c1       & 255) / 255f;
            return;
        }
        ratio = Math.max(0, Math.min(1, ratio));
        float inv = 1 - ratio;
        out[0] = ((c1 >> 16 & 255) / 255f) * inv + ((c2 >> 16 & 255) / 255f) * ratio;
        out[1] = ((c1 >>  8 & 255) / 255f) * inv + ((c2 >>  8 & 255) / 255f) * ratio;
        out[2] = ((c1       & 255) / 255f) * inv + ((c2       & 255) / 255f) * ratio;
    }

    private static boolean hasDarkColor(Color c1, Color c2) {
        return (c1.getRed() + c1.getGreen() + c1.getBlue()) / 3 <= 17
                || (c2.getRed() + c2.getGreen() + c2.getBlue()) / 3 <= 17;
    }

    private static void beginLegacy() {
        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.blendFunc(org.lwjgl.opengl.GL11.GL_SRC_ALPHA, org.lwjgl.opengl.GL11.GL_ONE);
    }

    private static void endLegacy() {
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }
}