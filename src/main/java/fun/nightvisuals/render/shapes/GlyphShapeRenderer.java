package fun.nightvisuals.render.shapes;

import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

public final class GlyphShapeRenderer {
    private GlyphShapeRenderer() {
    }

    public static void drawHeart(Matrix4f matrix, float size, float r, float g, float b, float a,
                                 Tessellator tess) {
        float[][] heart = new float[][]{
                {0.00f * size, -1.18f * size},
                {0.56f * size, -0.50f * size},
                {0.94f * size,  0.12f * size},
                {0.86f * size,  0.60f * size},
                {0.46f * size,  0.95f * size},
                {0.10f * size,  0.70f * size},
                {0.00f * size,  0.46f * size},
                {-0.10f * size, 0.70f * size},
                {-0.46f * size, 0.95f * size},
                {-0.86f * size, 0.60f * size},
                {-0.94f * size, 0.12f * size},
                {-0.56f * size, -0.50f * size}
        };
        SoftCircleRenderer.draw(matrix, -0.34f * size, 0.48f * size, size * 0.34f, size * 0.34f, r, g, b, a * 0.95f, a * 0.25f, 16, tess);
        SoftCircleRenderer.draw(matrix,  0.34f * size, 0.48f * size, size * 0.34f, size * 0.34f, r, g, b, a * 0.95f, a * 0.25f, 16, tess);
        ConcavePolygonRenderer.draw(matrix, heart, r, g, b, a, tess);
    }

    public static void drawStar(Matrix4f matrix, float size, float r, float g, float b, float a,
                                Tessellator tess) {
        float[][] sparkle = new float[][]{
                {0.00f * size, -1.26f * size},
                {0.18f * size, -0.36f * size},
                {0.92f * size, -0.92f * size},
                {0.38f * size, -0.18f * size},
                {1.26f * size,  0.00f * size},
                {0.38f * size,  0.18f * size},
                {0.92f * size,  0.92f * size},
                {0.18f * size,  0.36f * size},
                {0.00f * size,  1.26f * size},
                {-0.18f * size, 0.36f * size},
                {-0.92f * size, 0.92f * size},
                {-0.38f * size, 0.18f * size},
                {-1.26f * size, 0.00f * size},
                {-0.38f * size, -0.18f * size},
                {-0.92f * size, -0.92f * size},
                {-0.18f * size, -0.36f * size}
        };
        SoftCircleRenderer.draw(matrix, size * 0.24f, size * 0.24f, r, g, b, a * 0.72f, 0f, 14, tess);
        ConcavePolygonRenderer.draw(matrix, sparkle, r, g, b, a, tess);
    }

    public static void drawDollar(Matrix4f matrix, float size, float r, float g, float b, float a,
                                  Tessellator tess) {
        float w = size * 0.12f;

        float[][] sShape = new float[][]{
                {-0.42f * size - w, 0.92f * size},
                {-0.12f * size - w, 1.05f * size + w},
                {0.26f * size + w, 0.88f * size + w * 0.5f},
                {0.44f * size + w, 0.48f * size + w * 0.3f},
                {0.18f * size + w * 0.5f, 0.12f * size},
                {-0.22f * size - w * 0.5f, -0.06f * size},
                {-0.44f * size - w, -0.36f * size - w * 0.3f},
                {-0.20f * size - w, -0.82f * size - w},
                {0.18f * size + w, -1.02f * size - w},
                {0.48f * size + w, -0.86f * size - w * 0.5f},
                {0.48f * size - w, -0.86f * size},
                {0.18f * size - w, -1.02f * size},
                {-0.20f * size + w, -0.82f * size},
                {-0.44f * size + w, -0.36f * size},
                {-0.22f * size + w * 0.5f, -0.06f * size},
                {0.18f * size - w * 0.5f, 0.12f * size},
                {0.44f * size - w, 0.48f * size},
                {0.26f * size - w, 0.88f * size},
                {-0.12f * size + w, 1.05f * size},
                {-0.42f * size + w, 0.92f * size}
        };

        ConcavePolygonRenderer.draw(matrix, sShape, r, g, b, a, tess);

        BufferBuilder buf = tess.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        float halfWidth = size * 0.04f;
        addQuad(buf, matrix, -halfWidth, -1.18f * size, halfWidth, 1.18f * size, r, g, b, a);
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    public static void drawLightning(Matrix4f matrix, float size, float r, float g, float b, float a,
                                     Tessellator tess) {
        float[][] bolt = new float[][]{
                {0.34f * size, 1.28f * size},
                {-0.12f * size, 0.48f * size},
                {0.18f * size, 0.48f * size},
                {-0.06f * size, -0.06f * size},
                {0.28f * size, -0.06f * size},
                {-0.36f * size, -1.28f * size},
                {-0.06f * size, -0.38f * size},
                {-0.34f * size, -0.38f * size}
        };

        ConcavePolygonRenderer.draw(matrix, bolt, r, g, b, a, tess);
    }

    public static void drawGhostWisp(Matrix4f matrix, float size, float r, float g, float b, float a,
                                     Tessellator tess) {
        float[][] wisp = new float[][]{
                {0.00f * size, -1.18f * size},
                {0.58f * size, -0.62f * size},
                {0.70f * size,  0.08f * size},
                {0.48f * size,  0.76f * size},
                {0.18f * size,  1.08f * size},
                {0.14f * size,  0.54f * size},
                {0.00f * size,  0.92f * size},
                {-0.16f * size, 0.54f * size},
                {-0.24f * size, 1.06f * size},
                {-0.54f * size, 0.72f * size},
                {-0.72f * size, 0.04f * size},
                {-0.56f * size, -0.68f * size}
        };
        SoftCircleRenderer.draw(matrix, 0f, -0.20f * size, size * 0.70f, size * 0.82f, r, g, b, a * 0.88f, a * 0.20f, 20, tess);
        SoftCircleRenderer.draw(matrix, -0.24f * size, -0.48f * size, size * 0.22f, size * 0.22f, r, g, b, a * 0.62f, 0f, 12, tess);
        SoftCircleRenderer.draw(matrix,  0.24f * size, -0.48f * size, size * 0.22f, size * 0.22f, r, g, b, a * 0.62f, 0f, 12, tess);
        ConcavePolygonRenderer.draw(matrix, wisp, r, g, b, a * 0.92f, tess);
    }

    public static void drawSnowflake(Matrix4f matrix, float size, float r, float g, float b, float a,
                                     Tessellator tess) {
        SoftCircleRenderer.draw(matrix, size * 0.25f, size * 0.25f, r, g, b, a, a * 0.3f, 12, tess);

        GL11.glLineWidth(1.8f);
        BufferBuilder buf = tess.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        for (int i = 0; i < 6; i++) {
            float angle = (float) (i * Math.PI / 3.0);
            float cos = (float) Math.cos(angle);
            float sin = (float) Math.sin(angle);
            buf.vertex(matrix, 0, 0, 0).color(r, g, b, a);
            buf.vertex(matrix, cos * size, sin * size, 0).color(r, g, b, a * 0.6f);

            float branchX = cos * size * 0.5f;
            float branchY = sin * size * 0.5f;
            float branchAngle1 = angle + 0.78f;
            float branchAngle2 = angle - 0.78f;
            buf.vertex(matrix, branchX, branchY, 0).color(r, g, b, a);
            buf.vertex(matrix,
                    branchX + (float) Math.cos(branchAngle1) * size * 0.3f,
                    branchY + (float) Math.sin(branchAngle1) * size * 0.3f,
                    0).color(r, g, b, a * 0.4f);
            buf.vertex(matrix, branchX, branchY, 0).color(r, g, b, a);
            buf.vertex(matrix,
                    branchX + (float) Math.cos(branchAngle2) * size * 0.3f,
                    branchY + (float) Math.sin(branchAngle2) * size * 0.3f,
                    0).color(r, g, b, a * 0.4f);
        }
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    private static void addQuad(BufferBuilder buf, Matrix4f matrix, float x1, float y1, float x2, float y2,
                                float r, float g, float b, float a) {
        buf.vertex(matrix, x1, y1, 0).color(r, g, b, a);
        buf.vertex(matrix, x2, y1, 0).color(r, g, b, a);
        buf.vertex(matrix, x2, y2, 0).color(r, g, b, a);
        buf.vertex(matrix, x1, y2, 0).color(r, g, b, a);
    }
}
