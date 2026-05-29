package fun.nightvisuals.render.shapes;

import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import org.joml.Matrix4f;

public final class RingRenderer {
    private RingRenderer() {
    }

    public static void drawBand(Matrix4f matrix, float radius, float halfHeight, float r, float g, float b, float a,
                                Tessellator tess) {
        BufferBuilder buf = tess.begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
        for (int i = 0; i <= 60; i++) {
            float angle = (float) (i * Math.PI * 2.0 / 60);
            float x = (float) Math.cos(angle) * radius;
            float z = (float) Math.sin(angle) * radius;
            buf.vertex(matrix, x, halfHeight, z).color(r, g, b, a);
            buf.vertex(matrix, x, -halfHeight, z).color(r, g, b, a);
        }
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }
}