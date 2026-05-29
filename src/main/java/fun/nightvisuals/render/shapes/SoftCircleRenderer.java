package fun.nightvisuals.render.shapes;

import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import org.joml.Matrix4f;

public final class SoftCircleRenderer {
    private SoftCircleRenderer() {
    }

    public static void draw(Matrix4f matrix, float radiusX, float radiusY, float r, float g, float b,
                            float centerAlpha, float edgeAlpha, int segments,
                            Tessellator tess) {
        draw(matrix, 0f, 0f, radiusX, radiusY, r, g, b, centerAlpha, edgeAlpha, segments, tess);
    }

    public static void draw(Matrix4f matrix, float cx, float cy, float radiusX, float radiusY, float r, float g, float b,
                            float centerAlpha, float edgeAlpha, int segments,
                            Tessellator tess) {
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