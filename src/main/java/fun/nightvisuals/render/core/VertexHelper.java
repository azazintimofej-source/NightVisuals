package fun.nightvisuals.render.core;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.Window;
import org.joml.Matrix4f;

public final class VertexHelper {

    private VertexHelper() {}

    public static void drawQuadUV(float x, float y, float w, float h) {
        MinecraftClient client = MinecraftClient.getInstance();
        Window window = client.getWindow();
        double scale = window.getScaleFactor();
        float screenWidth = (float) (window.getFramebufferWidth() / scale);
        float screenHeight = (float) (window.getFramebufferHeight() / scale);

        float left   = (x / screenWidth)  * 2.0f - 1.0f;
        float right  = ((x + w) / screenWidth)  * 2.0f - 1.0f;
        float top    = 1.0f - (y / screenHeight) * 2.0f;
        float bottom = 1.0f - ((y + h) / screenHeight) * 2.0f;

        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
        buf.vertex(left,  bottom, 0).texture(0f, 1f);
        buf.vertex(right, bottom, 0).texture(1f, 1f);
        buf.vertex(right, top,    0).texture(1f, 0f);
        buf.vertex(left,  top,    0).texture(0f, 0f);
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    public static void drawQuadColor(Matrix4f matrix,
                                     float x, float y, float w, float h,
                                     float r, float g, float b, float a) {
        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        buf.vertex(matrix, x,     y + h, 0).color(r, g, b, a);
        buf.vertex(matrix, x + w, y + h, 0).color(r, g, b, a);
        buf.vertex(matrix, x + w, y,     0).color(r, g, b, a);
        buf.vertex(matrix, x,     y,     0).color(r, g, b, a);
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    public static void drawQuadColorCorners(Matrix4f matrix,
                                            float x, float y, float w, float h,
                                            int colorTL, int colorTR,
                                            int colorBR, int colorBL) {
        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        buf.vertex(matrix, x,     y,     0).color(r(colorTL), g(colorTL), b(colorTL), a(colorTL));
        buf.vertex(matrix, x + w, y,     0).color(r(colorTR), g(colorTR), b(colorTR), a(colorTR));
        buf.vertex(matrix, x + w, y + h, 0).color(r(colorBR), g(colorBR), b(colorBR), a(colorBR));
        buf.vertex(matrix, x,     y + h, 0).color(r(colorBL), g(colorBL), b(colorBL), a(colorBL));
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    public static void drawLine(Matrix4f matrix,
                                float x1, float y1, float x2, float y2,
                                float r, float g, float b, float a) {
        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        buf.vertex(matrix, x1, y1, 0).color(r, g, b, a);
        buf.vertex(matrix, x2, y2, 0).color(r, g, b, a);
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    public static void drawCircle(Matrix4f matrix,
                                  float cx, float cy, float radius,
                                  int segments,
                                  float r, float g, float b, float a) {
        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        buf.vertex(matrix, cx, cy, 0).color(r, g, b, a);
        for (int i = 0; i <= segments; i++) {
            float angle = (float)(2.0 * Math.PI * i / segments);
            float px = cx + (float) Math.cos(angle) * radius;
            float py = cy + (float) Math.sin(angle) * radius;
            buf.vertex(matrix, px, py, 0).color(r, g, b, a);
        }
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    public static void drawArc(Matrix4f matrix,
                               float cx, float cy, float radius,
                               float startAngle, float endAngle,
                               int segments, float lineWidth,
                               float r, float g, float b, float a) {
        double start = Math.toRadians(startAngle);
        double end   = Math.toRadians(endAngle);
        double step  = (end - start) / segments;

        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        for (int i = 0; i < segments; i++) {
            double a1 = start + i * step;
            double a2 = start + (i + 1) * step;
            buf.vertex(matrix,
                            cx + (float)(Math.cos(a1) * radius),
                            cy + (float)(Math.sin(a1) * radius), 0)
                    .color(r, g, b, a);
            buf.vertex(matrix,
                            cx + (float)(Math.cos(a2) * radius),
                            cy + (float)(Math.sin(a2) * radius), 0)
                    .color(r, g, b, a);
        }
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    public static void drawQuadUVCustom(Matrix4f matrix,
                                        float x, float y, float w, float h,
                                        float u0, float v0, float u1, float v1) {
        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
        buf.vertex(matrix, x,     y + h, 0).texture(u0, v1);
        buf.vertex(matrix, x + w, y + h, 0).texture(u1, v1);
        buf.vertex(matrix, x + w, y,     0).texture(u1, v0);
        buf.vertex(matrix, x,     y,     0).texture(u0, v0);
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    public static void drawTriangle(Matrix4f matrix,
                                    float x1, float y1,
                                    float x2, float y2,
                                    float x3, float y3,
                                    float r, float g, float b, float a) {
        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
        buf.vertex(matrix, x1, y1, 0).color(r, g, b, a);
        buf.vertex(matrix, x2, y2, 0).color(r, g, b, a);
        buf.vertex(matrix, x3, y3, 0).color(r, g, b, a);
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    public static void drawTriangleGradient(Matrix4f matrix,
                                            float x1, float y1, float r1, float g1, float b1, float a1,
                                            float x2, float y2, float r2, float g2, float b2, float a2,
                                            float x3, float y3, float r3, float g3, float b3, float a3) {
        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
        buf.vertex(matrix, x1, y1, 0).color(r1, g1, b1, a1);
        buf.vertex(matrix, x2, y2, 0).color(r2, g2, b2, a2);
        buf.vertex(matrix, x3, y3, 0).color(r3, g3, b3, a3);
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    private static float r(int c) { return ((c >> 16) & 0xFF) / 255f; }
    private static float g(int c) { return ((c >>  8) & 0xFF) / 255f; }
    private static float b(int c) { return ( c        & 0xFF) / 255f; }
    private static float a(int c) { return ((c >> 24) & 0xFF) / 255f; }
}