package fun.nightvisuals.render.effects.targetesp;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.cache.BillboardCache;
import fun.nightvisuals.cache.GhostDensityCache;
import fun.nightvisuals.render.color.EffectColorSampler;
import fun.nightvisuals.render.effects.GhostDensityHelper;
import fun.nightvisuals.render.shader.GhostShaderRenderer;
import fun.nightvisuals.render.shapes.RingRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

public final class TargetAuraRenderer {
    private static final float GHOST_RENDER_DISTANCE_SQ = 192f * 192f;
    private static final float GHOST_EXTRA_LAYER_DISTANCE_SQ = 96f * 96f;

    private TargetAuraRenderer() {}

    public static void renderGhostFromPoints(Vec3d cameraPos, float[] points,
                                             float ghostSize, float bodyWidth,
                                             int startColor, int endColor) {
        renderGhostFromPointsInternal(cameraPos, points, ghostSize, bodyWidth, startColor, endColor, false, false);
    }

    public static void renderGhostFromPointsUniform(Vec3d cameraPos, float[] points,
                                                    float ghostSize, float bodyWidth,
                                                    int startColor, int endColor) {
        renderGhostFromPointsInternal(cameraPos, points, ghostSize, bodyWidth, startColor, endColor, true, false);
    }

    public static void renderGhostFromPointsUniformNoDepth(Vec3d cameraPos, float[] points,
                                                           float ghostSize, float bodyWidth,
                                                           int startColor, int endColor) {
        renderGhostFromPointsInternal(cameraPos, points, ghostSize, bodyWidth, startColor, endColor, true, true);
    }

    private static void renderGhostFromPointsInternal(Vec3d cameraPos, float[] points,
                                                      float ghostSize, float bodyWidth,
                                                      int startColor, int endColor,
                                                      boolean uniformSize, boolean ignoreDepth) {
        if (points.length < 8) return;
        float baseRadius = 0.015f + ghostSize * 0.50f + bodyWidth * 0.02f;

        List<GhostDensityHelper.DensityPoint> source = new ArrayList<>(points.length / 4);
        for (int i = points.length - 4; i >= 0; i -= 4) {
            source.add(new GhostDensityHelper.DensityPoint(points[i], points[i + 1], points[i + 2], points[i + 3]));
        }

        int hashKey = Float.floatToIntBits(baseRadius) ^ (points.length / 4)
                ^ Float.floatToIntBits(points[0]) ^ Float.floatToIntBits(points[1]) ^ Float.floatToIntBits(points[2]);
        float[] dense = GhostDensityCache.getOrCompute(source,
                progress -> resolveUniformGhostRadius(baseRadius),
                0.22f, 0.012f, 0.030f, 8, hashKey);

        if (GhostShaderRenderer.isAvailable()) {
            GhostShaderRenderer.renderTrail(cameraPos, dense, baseRadius, startColor, endColor, uniformSize, ignoreDepth);
        } else {
            renderBillboardTrail(cameraPos, dense, baseRadius, startColor, endColor, uniformSize);
        }
    }

    public static float[] generateOrbitPoints(double targetX, double targetY, double targetZ,
                                              double targetWidth, double targetHeight,
                                              float time, int orbitIndex, int orbitCount,
                                              float radiusSetting, float lengthSetting,
                                              float speed) {
        OrbitShape shape = createOrbitShape(targetWidth, targetHeight, radiusSetting, lengthSetting);
        float offset = (float) (orbitIndex * Math.PI * 2.0 / orbitCount);
        int count = shape.segments + 1;
        float[] points = new float[count * 4];

        float angularTrailLength = shape.trailLength;

        for (int seg = 0; seg <= shape.segments; seg++) {
            float progress = remapGhostTrailProgress(seg / (float) shape.segments);

            float orbitTime = time - (progress * angularTrailLength / Math.max(0.1f, speed));

            double dynRadius = shape.orbitRadius + Math.sin(orbitTime * 1.5f + offset) * shape.waveRadius;
            double px = targetX + Math.cos(orbitTime + offset) * dynRadius;
            double pz = targetZ + Math.sin(orbitTime + offset) * dynRadius;
            double py = targetY + Math.sin(orbitTime * 2.0f + offset) * shape.verticalAmplitude;

            int idx = seg * 4;
            points[idx] = (float) px;
            points[idx + 1] = (float) py;
            points[idx + 2] = (float) pz;
            points[idx + 3] = progress;
        }
        return points;
    }

    public static float[] generateTrailPoints(double[] trailX, double[] trailY, double[] trailZ,
                                              int headIndex, boolean filled,
                                              double headX, double headY, double headZ) {
        int length = trailX.length;
        int count = filled ? length : headIndex;
        if (count < 2) return new float[0];

        float[] points = new float[(count + 1) * 4];
        points[0] = (float) headX; points[1] = (float) headY; points[2] = (float) headZ; points[3] = 0.0f;

        for (int i = 0; i < count; i++) {
            int idx = (headIndex - 1 - i + length * 2) % length;
            int pIdx = (i + 1) * 4;
            points[pIdx] = (float) trailX[idx];
            points[pIdx + 1] = (float) trailY[idx];
            points[pIdx + 2] = (float) trailZ[idx];
            points[pIdx + 3] = (float) (i + 1) / (count + 1);
        }
        return points;
    }

    public static void renderGhostOrbit(MatrixStack stack, Vec3d cameraPos,
                                        double targetX, double targetY, double targetZ,
                                        double targetWidth, double targetHeight,
                                        float time, int orbitIndex, int orbitCount,
                                        float radiusSetting, float lengthSetting, float ghostSizeSetting,
                                        int startColor, int endColor,
                                        float speed) {
        float[] points = generateOrbitPoints(targetX, targetY, targetZ, targetWidth, targetHeight,
                time, orbitIndex, orbitCount, radiusSetting, lengthSetting, speed);
        renderGhostFromPointsUniform(cameraPos, points, ghostSizeSetting, (float) targetWidth, startColor, endColor);
    }

    public static void renderTrailOrbit(Matrix4f matrix, Vec3d cameraPos,
                                        double targetX, double targetY, double targetZ,
                                        double targetWidth, double targetHeight,
                                        float time, int orbitCount,
                                        float radiusSetting, float lengthSetting, float ghostSizeSetting,
                                        int startColor, int endColor) {
        int segments = Math.max(24, Math.round(20f + lengthSetting * 10f));
        float trailLength = 0.55f + lengthSetting * 0.7f;
        double orbitRadius = Math.max(targetWidth * 0.8, 0.4) + radiusSetting * 0.45;
        double bobHeight = Math.max(0.12, targetHeight * 0.12);

        for (int orbit = 0; orbit < orbitCount; orbit++) {
            float offset = (float) (orbit * Math.PI * 2.0 / orbitCount);
            BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);

            for (int segment = 0; segment <= segments; segment++) {
                float progress = segment / (float) segments;
                float t = time - (progress * trailLength);
                int color = EffectColorSampler.sample(startColor, endColor, progress);

                double px = targetX + Math.cos(t + offset) * orbitRadius;
                double pz = targetZ + Math.sin(t + offset) * orbitRadius;
                double py = targetY + (Math.sin(t * 1.5f + offset) * bobHeight);
                Vec3d side = new Vec3d(Math.cos(t + offset), 0, Math.sin(t + offset))
                        .crossProduct(new Vec3d(0, 1, 0)).normalize();
                float thickness = (float) ((ghostSizeSetting * (0.14 + targetWidth * 0.16)) * (1f - progress));
                float alpha = EffectColorSampler.alpha(color) * (1f - progress);

                addTrailVertexPair(buffer, matrix, cameraPos, px, py, pz, side, thickness, color, alpha);
            }
            BufferRenderer.drawWithGlobalProgram(buffer.end());
        }
    }

    public static void renderPulseRing(Vec3d cameraPos, double x, double y, double z,
                                       float radius, int startColor, int endColor) {
        Tessellator tessellator = Tessellator.getInstance();
        MatrixStack stack = new MatrixStack();
        stack.translate(x - cameraPos.x, y - cameraPos.y, z - cameraPos.z);
        int color = EffectColorSampler.sample(startColor, endColor, 0.5f);
        RingRenderer.drawBand(stack.peek().getPositionMatrix(), radius, 0.05f,
                EffectColorSampler.red(color), EffectColorSampler.green(color),
                EffectColorSampler.blue(color), EffectColorSampler.alpha(color),
                tessellator);
    }

    public static void renderBillboardMarker(MatrixStack stack, Vec3d cameraPos,
                                             double x, double y, double z,
                                             Identifier texture, int color, float size) {
        stack.push();
        stack.translate(x - cameraPos.x, y - cameraPos.y + 0.5, z - cameraPos.z);
        stack.multiply(MinecraftClient.getInstance().gameRenderer.getCamera().getRotation());
        stack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(180));
        stack.scale(size, size, 1);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);
        drawMarkerQuad(stack.peek().getPositionMatrix(), color);
        stack.pop();
    }

    private static OrbitShape createOrbitShape(double targetWidth, double targetHeight,
                                               float radiusSetting, float lengthSetting) {
        int segments = Math.max(54, Math.round(34f + lengthSetting * 18f));
        double bodyRadius = Math.max(targetWidth * 0.78, 0.42);
        double orbitRadius = bodyRadius + radiusSetting * 0.54;
        double waveRadius = 0.10 + targetWidth * 0.10 + lengthSetting * 0.025;
        double verticalAmplitude = Math.max(0.55, targetHeight * 0.45) + lengthSetting * 0.08;
        float trailLength = 0.62f + lengthSetting * 0.92f;
        return new OrbitShape(segments, trailLength, orbitRadius, waveRadius, verticalAmplitude);
    }

    private static float remapGhostTrailProgress(float progress) {
        float clamped = Math.max(0.0f, Math.min(1.0f, progress));
        return 1.0f - (float) Math.pow(1.0f - clamped, 1.85f);
    }

    static float resolveGhostRadius(float baseRadius, float progress) {
        float tailToHead = 1.0f - progress;
        float eased = tailToHead * tailToHead * (3.0f - 2.0f * tailToHead);
        return baseRadius * (0.36f + eased * 1.12f);
    }

    static float resolveUniformGhostRadius(float baseRadius) {
        return baseRadius;
    }

    private static void renderBillboardTrail(Vec3d cameraPos, float[] points, float baseRadius,
                                             int startColor, int endColor, boolean uniformSize) {
        BillboardCache.update();
        float[] right = BillboardCache.right();
        float[] up = BillboardCache.up();

        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);

        for (int i = 0; i < points.length; i += 4) {
            float px = points[i] - (float) cameraPos.x;
            float py = points[i + 1] - (float) cameraPos.y;
            float pz = points[i + 2] - (float) cameraPos.z;

            float distSq = px * px + py * py + pz * pz;
            if (distSq > GHOST_RENDER_DISTANCE_SQ) continue;

            float progress = points[i + 3];
            float radius = (uniformSize ? resolveUniformGhostRadius(baseRadius) : resolveGhostRadius(baseRadius, progress)) * 1.7f;
            int color = EffectColorSampler.sample(startColor, endColor, progress);
            float r = EffectColorSampler.red(color);
            float g = EffectColorSampler.green(color);
            float b = EffectColorSampler.blue(color);
            float alpha = EffectColorSampler.alpha(color) * (0.12f + (1.0f - progress) * 0.34f);

            batchBillboardCircle(buffer, px, py, pz, right, up, radius * 0.78f, radius * 0.64f, r, g, b, alpha * 0.72f);
            if (distSq < GHOST_EXTRA_LAYER_DISTANCE_SQ) {
                batchBillboardCircle(buffer, px, py, pz, right, up, radius * 0.56f, radius * 0.48f, r, g, b, alpha * 0.32f);
            }
        }

        BufferRenderer.drawWithGlobalProgram(buffer.end());
    }

    private static final int BATCH_SEGMENTS = 12;
    private static final float[] BATCH_COS = new float[BATCH_SEGMENTS + 1];
    private static final float[] BATCH_SIN = new float[BATCH_SEGMENTS + 1];

    static {
        for (int i = 0; i <= BATCH_SEGMENTS; i++) {
            float angle = (float) (i * Math.PI * 2.0 / BATCH_SEGMENTS);
            BATCH_COS[i] = (float) Math.cos(angle);
            BATCH_SIN[i] = (float) Math.sin(angle);
        }
    }

    private static void batchBillboardCircle(BufferBuilder buf,
                                             float cx, float cy, float cz,
                                             float[] right, float[] up,
                                             float radiusX, float radiusY,
                                             float r, float g, float b, float centerAlpha) {
        for (int i = 0; i < BATCH_SEGMENTS; i++) {
            float c1 = BATCH_COS[i], s1 = BATCH_SIN[i];
            float c2 = BATCH_COS[i + 1], s2 = BATCH_SIN[i + 1];

            float ex1 = right[0] * c1 * radiusX + up[0] * s1 * radiusY;
            float ey1 = right[1] * c1 * radiusX + up[1] * s1 * radiusY;
            float ez1 = right[2] * c1 * radiusX + up[2] * s1 * radiusY;

            float ex2 = right[0] * c2 * radiusX + up[0] * s2 * radiusY;
            float ey2 = right[1] * c2 * radiusX + up[1] * s2 * radiusY;
            float ez2 = right[2] * c2 * radiusX + up[2] * s2 * radiusY;

            buf.vertex(cx, cy, cz).color(r, g, b, centerAlpha);
            buf.vertex(cx + ex1, cy + ey1, cz + ez1).color(r, g, b, 0f);
            buf.vertex(cx + ex2, cy + ey2, cz + ez2).color(r, g, b, 0f);
        }
    }

    private static void addTrailVertexPair(BufferBuilder buffer, Matrix4f matrix, Vec3d cameraPos,
                                           double px, double py, double pz,
                                           Vec3d side, float thickness, int color, float alpha) {
        buffer.vertex(matrix,
                        (float) (px - cameraPos.x + side.x * thickness),
                        (float) (py - cameraPos.y),
                        (float) (pz - cameraPos.z + side.z * thickness))
                .color(EffectColorSampler.red(color), EffectColorSampler.green(color),
                        EffectColorSampler.blue(color), alpha);
        buffer.vertex(matrix,
                        (float) (px - cameraPos.x - side.x * thickness),
                        (float) (py - cameraPos.y),
                        (float) (pz - cameraPos.z - side.z * thickness))
                .color(EffectColorSampler.red(color), EffectColorSampler.green(color),
                        EffectColorSampler.blue(color), alpha);
    }

    private static void drawMarkerQuad(Matrix4f matrix, int color) {
        float r = EffectColorSampler.red(color);
        float g = EffectColorSampler.green(color);
        float b = EffectColorSampler.blue(color);
        float a = EffectColorSampler.alpha(color);

        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        buffer.vertex(matrix, -1, -1, 0).texture(0, 0).color(r, g, b, a);
        buffer.vertex(matrix, -1, 1, 0).texture(0, 1).color(r, g, b, a);
        buffer.vertex(matrix, 1, 1, 0).texture(1, 1).color(r, g, b, a);
        buffer.vertex(matrix, 1, -1, 0).texture(1, 0).color(r, g, b, a);
        BufferRenderer.drawWithGlobalProgram(buffer.end());
    }

    private record OrbitShape(int segments, float trailLength, double orbitRadius,
                              double waveRadius, double verticalAmplitude) {}
}
