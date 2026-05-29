package fun.nightvisuals.render.effects.customworld;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.cache.CustomWorldShapeCache;
import fun.nightvisuals.render.effects.WorldRenderPipeline;
import fun.nightvisuals.render.shader.ParticleShaderRenderer;
import fun.nightvisuals.render.shapes.SoftCircleRenderer;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.awt.Color;
import java.util.List;

public final class WorldParticleRenderer {

    private WorldParticleRenderer() {}

    public static void render(MatrixStack matrices, float tickDelta, List<WorldParticle> particles,
                              Vec3d camPos, Quaternionf camRot, float particleSize, float lifeDuration,
                              boolean gradient, int baseColor, int gradientStart, int gradientEnd,
                              String currentShape, double maxRenderRadius, Color c1, Color c2) {
        if (particles.isEmpty()) return;

        long now = System.currentTimeMillis();
        double maxDistanceSq = Math.pow(maxRenderRadius + 24f, 2);

        if (ShapeResolver.usesPureShaderShape(currentShape)) {
            if (renderWithShader(now, tickDelta, particles, camPos, particleSize, lifeDuration,
                    gradient, baseColor, gradientStart, gradientEnd, currentShape, maxDistanceSq, c1, c2, true)) {
                renderWithShader(now, tickDelta, particles, camPos, particleSize, lifeDuration,
                        gradient, baseColor, gradientStart, gradientEnd, currentShape, maxDistanceSq, c1, c2, false);
                return;
            }
        }

        if (!ShapeResolver.usesCenterGlowGlyph(currentShape)) {
            renderWithShader(now, tickDelta, particles, camPos, particleSize, lifeDuration,
                    gradient, baseColor, gradientStart, gradientEnd, currentShape, maxDistanceSq, c1, c2, false);
        }

        boolean needAdditive = !ShapeResolver.hasDarkColor(c1, c2);
        WorldRenderPipeline.begin3D(needAdditive);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        Tessellator tess = Tessellator.getInstance();

        for (WorldParticle p : particles) {
            double dx = p.x - camPos.x;
            double dy = p.y - camPos.y;
            double dz = p.z - camPos.z;
            if ((dx * dx + dy * dy + dz * dz) > maxDistanceSq) continue;

            float progress = MathHelper.clamp((now - p.startTime) / lifeDuration, 0f, 1f);
            float alpha = 1.0f - progress;

            int color = gradient ? ShapeResolver.interpolateColor(gradientStart, gradientEnd, progress) : baseColor;
            float r = ((color >> 16) & 0xFF) / 255f;
            float g = ((color >> 8) & 0xFF) / 255f;
            float b = (color & 0xFF) / 255f;

            double rx = p.prevX + (p.x - p.prevX) * tickDelta - camPos.x;
            double ry = p.prevY + (p.y - p.prevY) * tickDelta - camPos.y;
            double rz = p.prevZ + (p.z - p.prevZ) * tickDelta - camPos.z;

            matrices.push();
            matrices.translate(rx, ry, rz);
            matrices.multiply(camRot);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(p.rotation));

            Matrix4f m = matrices.peek().getPositionMatrix();

            if (ShapeResolver.usesCenterGlowGlyph(currentShape)) {
                drawCenterGlow(m, particleSize, r, g, b, alpha, currentShape, tess);
            }

            switch (currentShape) {
                case "Круг" -> drawCircle(m, particleSize, r, g, b, alpha, tess);
                case "Квадрат" -> drawSquare(m, particleSize, r, g, b, alpha, tess);
                case "Сердце" -> drawHeart(m, particleSize, r, g, b, alpha, tess);
                case "Звезда" -> drawStar(m, particleSize, r, g, b, alpha, tess);
                default -> {}
            }

            matrices.pop();
        }

        WorldRenderPipeline.end();
    }

    private static boolean renderWithShader(long now, float tickDelta, List<WorldParticle> particles,
                                            Vec3d camPos, float particleSize, float lifeDuration,
                                            boolean gradient, int baseColor, int gradientStart, int gradientEnd,
                                            String currentShape, double maxDistanceSq, Color c1, Color c2,
                                            boolean pureShader) {
        int particleCount = Math.min(particles.size(), 512);
        if (particleCount <= 0) return false;

        float[] batch = new float[particleCount * 9];
        int count = 0;

        for (WorldParticle p : particles) {
            if (count >= particleCount) break;
            double dx = p.x - camPos.x;
            double dy = p.y - camPos.y;
            double dz = p.z - camPos.z;
            if ((dx * dx + dy * dy + dz * dz) > maxDistanceSq) continue;

            float progress = MathHelper.clamp((now - p.startTime) / lifeDuration, 0f, 1f);
            float alpha = 1.0f - progress;
            int color = gradient ? ShapeResolver.interpolateColor(gradientStart, gradientEnd, progress) : baseColor;

            double renderX = p.prevX + (p.x - p.prevX) * tickDelta;
            double renderY = p.prevY + (p.y - p.prevY) * tickDelta;
            double renderZ = p.prevZ + (p.z - p.prevZ) * tickDelta;

            int base = count * 9;
            batch[base] = (float) renderX;
            batch[base + 1] = (float) renderY;
            batch[base + 2] = (float) renderZ;
            batch[base + 3] = pureShader
                    ? ShapeResolver.resolveShaderSize(currentShape, particleSize)
                    : ShapeResolver.resolveAuraSize(currentShape, particleSize);
            batch[base + 4] = p.rotation;
            batch[base + 5] = ((color >> 16) & 0xFF) / 255f;
            batch[base + 6] = ((color >> 8) & 0xFF) / 255f;
            batch[base + 7] = (color & 0xFF) / 255f;
            batch[base + 8] = pureShader ? alpha : alpha * ShapeResolver.resolveAuraAlpha(currentShape);
            count++;
        }

        if (count == 0) return false;

        return ParticleShaderRenderer.renderBatch(
                camPos, batch, count,
                ShapeResolver.resolveShaderShape(currentShape),
                false,
                ShapeResolver.hasDarkColor(c1, c2),
                pureShader ? ShapeResolver.resolveGlowIntensity(currentShape) : ShapeResolver.resolveAuraGlow(currentShape)
        );
    }

    private static void drawCircle(Matrix4f m, float s, float r, float g, float b, float a, Tessellator tess) {
        drawTriangleFan(m, s, r, g, b, a * 0.3f, 0f, CustomWorldShapeCache.CIRCLE_OUTER, tess);
        drawTriangleFan(m, s, r, g, b, a, a * 0.6f, CustomWorldShapeCache.CIRCLE_CORE, tess);
    }

    private static void drawSquare(Matrix4f m, float s, float r, float g, float b, float a, Tessellator tess) {
        BufferBuilder buf = tess.begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        buf.vertex(m, 0f, 0f, 0f).color(r, g, b, a * 0.25f);
        float sg = s * 1.6f;
        buf.vertex(m, -sg, -sg, 0f).color(r, g, b, 0f);
        buf.vertex(m, sg, -sg, 0f).color(r, g, b, 0f);
        buf.vertex(m, sg, sg, 0f).color(r, g, b, 0f);
        buf.vertex(m, -sg, sg, 0f).color(r, g, b, 0f);
        buf.vertex(m, -sg, -sg, 0f).color(r, g, b, 0f);
        BufferRenderer.drawWithGlobalProgram(buf.end());

        buf = tess.begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        buf.vertex(m, 0f, 0f, 0f).color(r, g, b, a);
        buf.vertex(m, -s, -s, 0f).color(r, g, b, a * 0.5f);
        buf.vertex(m, s, -s, 0f).color(r, g, b, a * 0.5f);
        buf.vertex(m, s, s, 0f).color(r, g, b, a * 0.5f);
        buf.vertex(m, -s, s, 0f).color(r, g, b, a * 0.5f);
        buf.vertex(m, -s, -s, 0f).color(r, g, b, a * 0.5f);
        BufferRenderer.drawWithGlobalProgram(buf.end());

        RenderSystem.lineWidth(1.5f);
        buf = tess.begin(VertexFormat.DrawMode.DEBUG_LINE_STRIP, VertexFormats.POSITION_COLOR);
        buf.vertex(m, -s, -s, 0f).color(r, g, b, a);
        buf.vertex(m, s, -s, 0f).color(r, g, b, a);
        buf.vertex(m, s, s, 0f).color(r, g, b, a);
        buf.vertex(m, -s, s, 0f).color(r, g, b, a);
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    private static void drawHeart(Matrix4f m, float s, float r, float g, float b, float a, Tessellator tess) {
        drawTriangleFan(m, s, r, g, b, a * 0.25f, 0f, CustomWorldShapeCache.HEART_OUTER, tess);
        drawTriangleFan(m, s, r, g, b, a, a * 0.5f, CustomWorldShapeCache.HEART_CORE, tess);
    }

    private static void drawStar(Matrix4f m, float s, float r, float g, float b, float a, Tessellator tess) {
        drawTriangleFan(m, s, r, g, b, a * 0.3f, 0f, CustomWorldShapeCache.STAR_OUTER, tess);
        drawTriangleFan(m, s, r, g, b, a, a * 0.6f, CustomWorldShapeCache.STAR_CORE, tess);
    }

    private static void drawCenterGlow(Matrix4f matrix, float size, float r, float g, float b, float a,
                                       String currentShape, Tessellator tess) {
        float glowSize = switch (currentShape) {
            case "Сердце" -> size * 1.05f;
            case "Звезда" -> size * 1.12f;
            default -> size;
        };
        float coreAlpha = switch (currentShape) {
            case "Сердце" -> a * 0.45f;
            case "Звезда" -> a * 0.52f;
            default -> a * 0.4f;
        };
        float outerAlpha = switch (currentShape) {
            case "Сердце" -> a * 0.12f;
            case "Звезда" -> a * 0.16f;
            default -> a * 0.1f;
        };
        SoftCircleRenderer.draw(matrix, glowSize * 1.55f, glowSize * 1.55f, r, g, b, outerAlpha, 0f, 20, tess);
        SoftCircleRenderer.draw(matrix, glowSize, glowSize, r, g, b, coreAlpha, 0f, 18, tess);
    }

    private static void drawTriangleFan(Matrix4f matrix, float scale, float r, float g, float b,
                                        float centerAlpha, float edgeAlpha, float[] points, Tessellator tess) {
        BufferBuilder buf = tess.begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        buf.vertex(matrix, 0f, 0f, 0f).color(r, g, b, centerAlpha);
        for (int i = 0; i < points.length; i += 2) {
            buf.vertex(matrix, points[i] * scale, points[i + 1] * scale, 0f).color(r, g, b, edgeAlpha);
        }
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }
}
