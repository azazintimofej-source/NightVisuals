package fun.nightvisuals.render.shapes;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.*;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

public final class VolumetricShapeRenderer {
    private VolumetricShapeRenderer() {
    }

    public static void drawGhostCloud(Matrix4f matrix, float size, float r, float g, float b, float a,
                                      Tessellator tess) {
        SoftCircleRenderer.draw(matrix, size, size, r, g, b, a, a * 0.35f, 16, tess);
    }

    public static void drawNeonRhombus(Matrix4f matrix, float size, float r, float g, float b, float a,
                                       Tessellator tess) {
        BufferBuilder buf = tess.begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        buf.vertex(matrix, 0f, 0f, 0f).color(r, g, b, a);
        for (int i = 0; i <= 4; i++) {
            float rot = (float) (i * Math.PI * 2.0 / 4);
            buf.vertex(matrix, (float) Math.cos(rot) * size, (float) Math.sin(rot) * size, 0f).color(r, g, b, 0f);
        }
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    public static void drawFlatCrystal(Matrix4f matrix, float size, float r, float g, float b, float a,
                                       Tessellator tess) {
        float width = size * 0.55f;
        float height = size * 1.2f;
        BufferBuilder buf = tess.begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        buf.vertex(matrix, 0f, 0f, 0f).color(r, g, b, a);
        buf.vertex(matrix, 0f, height, 0f).color(r, g, b, 0f);
        buf.vertex(matrix, width, 0f, 0f).color(r, g, b, a * 0.6f);
        buf.vertex(matrix, 0f, -height, 0f).color(r, g, b, 0f);
        buf.vertex(matrix, -width, 0f, 0f).color(r, g, b, a * 0.6f);
        buf.vertex(matrix, 0f, height, 0f).color(r, g, b, 0f);
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    public static void drawTriangle3D(Matrix4f matrix, float size, float r, float g, float b, float a,
                                      Tessellator tess) {
        float[][] vertices = {{0, size, 0}, {-size, -size, -size}, {size, -size, -size}, {0, -size, size}};
        int[][] faces = {{0, 1, 2}, {0, 2, 3}, {0, 3, 1}, {1, 3, 2}};
        BufferBuilder buf = tess.begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
        for (int[] face : faces) {
            for (int vertexIndex : face) {
                float[] vertex = vertices[vertexIndex];
                buf.vertex(matrix, vertex[0], vertex[1], vertex[2]).color(r, g, b, a);
            }
        }
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    public static void drawSphere(Matrix4f matrix, float radius, float r, float g, float b, float a,
                                  Tessellator tess) {
        int steps = 12;
        for (int i = 0; i < steps; i++) {
            float lat0 = (float) (Math.PI * (-0.5 + (float) i / steps));
            float z0 = (float) Math.sin(lat0);
            float zr0 = (float) Math.cos(lat0);
            float lat1 = (float) (Math.PI * (-0.5 + (float) (i + 1) / steps));
            float z1 = (float) Math.sin(lat1);
            float zr1 = (float) Math.cos(lat1);
            BufferBuilder buf = tess.begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
            for (int j = 0; j <= steps; j++) {
                float lng = (float) (2 * Math.PI * (float) j / steps);
                float x = (float) Math.cos(lng);
                float y = (float) Math.sin(lng);
                buf.vertex(matrix, x * zr0 * radius, y * zr0 * radius, z0 * radius).color(r, g, b, a);
                buf.vertex(matrix, x * zr1 * radius, y * zr1 * radius, z1 * radius).color(r, g, b, a);
            }
            BufferRenderer.drawWithGlobalProgram(buf.end());
        }
    }

    public static void drawCone(Matrix4f matrix, float radius, float height,
                                float tipR, float tipG, float tipB, float tipA,
                                float baseR, float baseG, float baseB, float baseA,
                                Tessellator tess) {
        int segments = 64;
        RenderSystem.depthMask(false);

        RenderSystem.disableCull();
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glCullFace(GL11.GL_FRONT);

        BufferBuilder buf = tess.begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
        for (int i = 0; i <= segments; i++) {
            float angle = (float) (i * Math.PI * 2.0 / segments);
            float x = (float) Math.cos(angle) * radius;
            float z = (float) Math.sin(angle) * radius;
            buf.vertex(matrix, 0, height, 0).color(tipR, tipG, tipB, tipA);
            buf.vertex(matrix, x, 0, z).color(baseR, baseG, baseB, baseA);
        }
        BufferRenderer.drawWithGlobalProgram(buf.end());

        GL11.glCullFace(GL11.GL_BACK);

        buf = tess.begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
        for (int i = 0; i <= segments; i++) {
            float angle = (float) (i * Math.PI * 2.0 / segments);
            float x = (float) Math.cos(angle) * radius;
            float z = (float) Math.sin(angle) * radius;
            buf.vertex(matrix, 0, height, 0).color(tipR, tipG, tipB, tipA);
            buf.vertex(matrix, x, 0, z).color(baseR, baseG, baseB, baseA);
        }
        BufferRenderer.drawWithGlobalProgram(buf.end());

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
    }
}