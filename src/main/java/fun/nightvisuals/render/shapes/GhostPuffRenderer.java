package fun.nightvisuals.render.shapes;

import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import org.joml.Matrix4f;

public final class GhostPuffRenderer {

    private static final int SEGMENTS = 10;
    private static final float TWO_PI = (float) (Math.PI * 2.0);
    private static final float[] COS = new float[SEGMENTS + 1];
    private static final float[] SIN = new float[SEGMENTS + 1];

    static {
        for (int i = 0; i <= SEGMENTS; i++) {
            float angle = i * TWO_PI / SEGMENTS;
            COS[i] = (float) Math.cos(angle);
            SIN[i] = (float) Math.sin(angle);
        }
    }

    private GhostPuffRenderer() {}

    public static void draw(Matrix4f matrix, float size, float r, float g, float b, float a, float phase,
                            Tessellator tess) {
        drawSoftCircle(matrix, 0f, 0f, size * 0.78f, size * 0.64f, r, g, b, a * 0.72f, 0f, 26, tess);
        float tailY = -size * 0.34f;
        drawSoftCircle(matrix, -size * 0.14f, tailY + (float) Math.sin(phase) * size * 0.03f,
                size * 0.22f, size * 0.24f, r, g, b, a * 0.18f, 0f, 16, tess);
        drawSoftCircle(matrix, 0f, tailY - size * 0.05f - (float) Math.cos(phase * 1.17f) * size * 0.025f,
                size * 0.24f, size * 0.28f, r, g, b, a * 0.16f, 0f, 16, tess);
        drawSoftCircle(matrix, size * 0.14f, tailY + (float) Math.sin(phase + 0.9f) * size * 0.03f,
                size * 0.22f, size * 0.24f, r, g, b, a * 0.18f, 0f, 16, tess);
    }

    public static void drawDense(Matrix4f matrix, float size, float r, float g, float b, float a, float phase,
                                 Tessellator tess) {
        draw(matrix, size, r, g, b, a, phase, tess);
        drawSoftCircle(matrix, 0f, size * 0.02f, size * 0.56f, size * 0.48f, r, g, b, a * 0.32f, 0f, 22, tess);
    }

    public static void drawLite(Matrix4f matrix, float size, float r, float g, float b, float a, float phase,
                                Tessellator tess) {
        drawSoftCircle(matrix, 0f, 0f, size * 0.78f, size * 0.64f, r, g, b, a * 0.72f, 0f, 20, tess);
        float tailY = -size * 0.34f;
        drawSoftCircle(matrix, 0f, tailY - size * 0.04f - (float) Math.cos(phase * 1.17f) * size * 0.02f,
                size * 0.24f, size * 0.28f, r, g, b, a * 0.15f, 0f, 12, tess);
    }

    public static void batchDense(Matrix4f matrix, float size, float r, float g, float b, float a, float phase,
                                  BufferBuilder buf) {
        batchCircle(buf, matrix, 0f, 0f, size * 0.78f, size * 0.64f, r, g, b, a * 0.72f);
        batchCircle(buf, matrix, 0f, size * 0.02f, size * 0.56f, size * 0.48f, r, g, b, a * 0.32f);
        float tailY = -size * 0.34f;
        batchCircle(buf, matrix, -size * 0.14f, tailY + (float) Math.sin(phase) * size * 0.03f,
                size * 0.22f, size * 0.24f, r, g, b, a * 0.18f);
        batchCircle(buf, matrix, 0f, tailY - size * 0.05f - (float) Math.cos(phase * 1.17f) * size * 0.025f,
                size * 0.24f, size * 0.28f, r, g, b, a * 0.16f);
        batchCircle(buf, matrix, size * 0.14f, tailY + (float) Math.sin(phase + 0.9f) * size * 0.03f,
                size * 0.22f, size * 0.24f, r, g, b, a * 0.18f);
    }

    public static void batchLite(Matrix4f matrix, float size, float r, float g, float b, float a, float phase,
                                 BufferBuilder buf) {
        batchCircle(buf, matrix, 0f, 0f, size * 0.78f, size * 0.64f, r, g, b, a * 0.72f);
        float tailY = -size * 0.34f;
        batchCircle(buf, matrix, 0f, tailY - size * 0.04f,
                size * 0.24f, size * 0.28f, r, g, b, a * 0.15f);
    }

    private static void batchCircle(BufferBuilder buf, Matrix4f matrix,
                                    float cx, float cy, float radiusX, float radiusY,
                                    float r, float g, float b, float centerAlpha) {
        for (int i = 0; i < SEGMENTS; i++) {
            float px1 = cx + COS[i] * radiusX;
            float py1 = cy + SIN[i] * radiusY;
            float px2 = cx + COS[i + 1] * radiusX;
            float py2 = cy + SIN[i + 1] * radiusY;

            buf.vertex(matrix, cx, cy, 0f).color(r, g, b, centerAlpha);
            buf.vertex(matrix, px1, py1, 0f).color(r, g, b, 0f);
            buf.vertex(matrix, px2, py2, 0f).color(r, g, b, 0f);
        }
    }

    private static void drawSoftCircle(Matrix4f matrix, float cx, float cy, float radiusX, float radiusY,
                                       float r, float g, float b, float centerAlpha, float edgeAlpha,
                                       int segments, Tessellator tess) {
        BufferBuilder buf = tess.begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        buf.vertex(matrix, cx, cy, 0f).color(r, g, b, centerAlpha);
        for (int i = 0; i <= segments; i++) {
            float angle = (float) (i * Math.PI * 2.0 / segments);
            float px = cx + (float) Math.cos(angle) * radiusX;
            float py = cy + (float) Math.sin(angle) * radiusY;
            buf.vertex(matrix, px, py, 0f).color(r, g, b, edgeAlpha);
        }
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }
}