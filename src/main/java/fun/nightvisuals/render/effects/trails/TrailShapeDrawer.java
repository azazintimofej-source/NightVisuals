package fun.nightvisuals.render.effects.trails;

import net.minecraft.client.render.*;
import org.joml.Matrix4f;

public final class TrailShapeDrawer {
    private TrailShapeDrawer() {}

    public static void draw(Matrix4f m, Tessellator t, TrailShape shape,
                            float s, float r, float g, float b, float a) {
        switch (shape) {
            case CIRCLE    -> drawCircle(m, t, s, r, g, b, a);
            case SQUARE    -> drawSquare(m, t, s, r, g, b, a);
            case STAR      -> drawStar(m, t, s, r, g, b, a);
            case HEART     -> drawHeart(m, t, s, r, g, b, a);
            case DOLLAR    -> drawDollar(m, t, s, r, g, b, a);
            case LIGHTNING -> drawLightning(m, t, s, r, g, b, a);
            case CUBE      -> drawCube(m, t, s, r, g, b, a);
            case DIAMOND   -> drawDiamond(m, t, s, r, g, b, a);
            case SNOWFLAKE -> drawSnowflake(m, t, s, r, g, b, a);
            case FLAME     -> drawFlame(m, t, s, r, g, b, a);
            case SPIRAL    -> drawSpiral(m, t, s, r, g, b, a);
            case CROSS     -> drawCross(m, t, s, r, g, b, a);
            default -> {
            }
        }
    }

    private static void drawCircle(Matrix4f m, Tessellator t, float s, float r, float g, float b, float a) {
        int segments = 64;
        BufferBuilder buf = t.begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        buf.vertex(m, 0, 0, 0).color(r, g, b, a);
        for (int i = 0; i <= segments; i++) {
            float angle = (float)(Math.PI * 2 * i / segments);
            float x = (float)Math.cos(angle) * s;
            float y = (float)Math.sin(angle) * s;
            buf.vertex(m, x, y, 0).color(r, g, b, a * 0.7f);
        }
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    private static void drawSquare(Matrix4f m, Tessellator t, float s, float r, float g, float b, float a) {
        BufferBuilder buf = t.begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        buf.vertex(m, 0, 0, 0).color(r, g, b, a);
        buf.vertex(m, -s, -s, 0).color(r, g, b, a * 0.8f);
        buf.vertex(m,  s, -s, 0).color(r, g, b, a * 0.8f);
        buf.vertex(m,  s,  s, 0).color(r, g, b, a * 0.8f);
        buf.vertex(m, -s,  s, 0).color(r, g, b, a * 0.8f);
        buf.vertex(m, -s, -s, 0).color(r, g, b, a * 0.8f);
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    private static void drawLightning(Matrix4f m, Tessellator t, float s, float r, float g, float b, float a) {
        BufferBuilder buf = t.begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        buf.vertex(m, 0, 0, 0).color(r, g, b, a);
        buf.vertex(m,  0.34f * s,  1.28f * s, 0).color(r, g, b, a * 0.8f);
        buf.vertex(m, -0.12f * s,  0.48f * s, 0).color(r, g, b, a * 0.9f);
        buf.vertex(m,  0.18f * s,  0.48f * s, 0).color(r, g, b, a * 0.9f);
        buf.vertex(m, -0.06f * s, -0.06f * s, 0).color(r, g, b, a);
        buf.vertex(m,  0.28f * s, -0.06f * s, 0).color(r, g, b, a);
        buf.vertex(m, -0.36f * s, -1.28f * s, 0).color(r, g, b, a * 0.8f);
        buf.vertex(m, -0.06f * s, -0.38f * s, 0).color(r, g, b, a * 0.9f);
        buf.vertex(m, -0.34f * s, -0.38f * s, 0).color(r, g, b, a * 0.9f);
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    private static void drawStar(Matrix4f m, Tessellator t, float s, float r, float g, float b, float a) {
        BufferBuilder buf = t.begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        buf.vertex(m, 0, 0, 0).color(r, g, b, a);
        
        float[][] sparkle = new float[][]{
                {0.00f * s, -1.26f * s},
                {0.18f * s, -0.36f * s},
                {0.92f * s, -0.92f * s},
                {0.38f * s, -0.18f * s},
                {1.26f * s,  0.00f * s},
                {0.38f * s,  0.18f * s},
                {0.92f * s,  0.92f * s},
                {0.18f * s,  0.36f * s},
                {0.00f * s,  1.26f * s},
                {-0.18f * s, 0.36f * s},
                {-0.92f * s, 0.92f * s},
                {-0.38f * s, 0.18f * s},
                {-1.26f * s, 0.00f * s},
                {-0.38f * s, -0.18f * s},
                {-0.92f * s, -0.92f * s},
                {-0.18f * s, -0.36f * s}
        };
        
        for (float[] point : sparkle) {
            buf.vertex(m, point[0], point[1], 0).color(r, g, b, a * 0.8f);
        }
        buf.vertex(m, sparkle[0][0], sparkle[0][1], 0).color(r, g, b, a * 0.8f);
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    private static void drawHeart(Matrix4f m, Tessellator t, float s, float r, float g, float b, float a) {
        BufferBuilder buf = t.begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        buf.vertex(m, 0, 0, 0).color(r, g, b, a);
        
        float[][] heart = new float[][]{
                {0.00f * s, -1.18f * s},
                {0.56f * s, -0.50f * s},
                {0.94f * s,  0.12f * s},
                {0.86f * s,  0.60f * s},
                {0.46f * s,  0.95f * s},
                {0.10f * s,  0.70f * s},
                {0.00f * s,  0.46f * s},
                {-0.10f * s, 0.70f * s},
                {-0.46f * s, 0.95f * s},
                {-0.86f * s, 0.60f * s},
                {-0.94f * s, 0.12f * s},
                {-0.56f * s, -0.50f * s}
        };
        
        for (float[] point : heart) {
            buf.vertex(m, point[0], point[1], 0).color(r, g, b, a * 0.85f);
        }
        buf.vertex(m, heart[0][0], heart[0][1], 0).color(r, g, b, a * 0.85f);
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    private static void drawDollar(Matrix4f m, Tessellator t, float s, float r, float g, float b, float a) {
        float w = s * 0.12f;
        
        BufferBuilder buf = t.begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        buf.vertex(m, 0, 0, 0).color(r, g, b, a);
        
        float[][] sShape = new float[][]{
                {-0.42f * s - w, 0.92f * s},
                {-0.12f * s - w, 1.05f * s + w},
                {0.26f * s + w, 0.88f * s + w * 0.5f},
                {0.44f * s + w, 0.48f * s + w * 0.3f},
                {0.18f * s + w * 0.5f, 0.12f * s},
                {-0.22f * s - w * 0.5f, -0.06f * s},
                {-0.44f * s - w, -0.36f * s - w * 0.3f},
                {-0.20f * s - w, -0.82f * s - w},
                {0.18f * s + w, -1.02f * s - w},
                {0.48f * s + w, -0.86f * s - w * 0.5f},
                {0.48f * s - w, -0.86f * s},
                {0.18f * s - w, -1.02f * s},
                {-0.20f * s + w, -0.82f * s},
                {-0.44f * s + w, -0.36f * s},
                {-0.22f * s + w * 0.5f, -0.06f * s},
                {0.18f * s - w * 0.5f, 0.12f * s},
                {0.44f * s - w, 0.48f * s},
                {0.26f * s - w, 0.88f * s},
                {-0.12f * s + w, 1.05f * s},
                {-0.42f * s + w, 0.92f * s}
        };
        
        for (float[] point : sShape) {
            buf.vertex(m, point[0], point[1], 0).color(r, g, b, a * 0.9f);
        }
        BufferRenderer.drawWithGlobalProgram(buf.end());

        buf = t.begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
        float halfWidth = s * 0.04f;
        buf.vertex(m, -halfWidth, -1.18f * s, 0).color(r, g, b, a);
        buf.vertex(m,  halfWidth, -1.18f * s, 0).color(r, g, b, a);
        buf.vertex(m, -halfWidth,  1.18f * s, 0).color(r, g, b, a);
        buf.vertex(m,  halfWidth,  1.18f * s, 0).color(r, g, b, a);
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    private static void drawCube(Matrix4f m, Tessellator t, float sz, float r, float g, float b, float a) {
        float s = sz * 0.7f;
        BufferBuilder buf = t.begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
        buf.vertex(m, -s, -s, 0).color(r, g, b, a); buf.vertex(m, s, -s, 0).color(r, g, b, a);
        buf.vertex(m, -s,  s, 0).color(r, g, b, a); buf.vertex(m, s,  s, 0).color(r, g, b, a);
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    private static void drawDiamond(Matrix4f m, Tessellator t, float s, float r, float g, float b, float a) {
        BufferBuilder buf = t.begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        buf.vertex(m, 0, 0, 0).color(r, g, b, a);
        buf.vertex(m, 0,  s, 0).color(r, g, b, a * 0.7f);
        buf.vertex(m,  s * 0.6f, 0, 0).color(r, g, b, a * 0.7f);
        buf.vertex(m, 0, -s, 0).color(r, g, b, a * 0.7f);
        buf.vertex(m, -s * 0.6f, 0, 0).color(r, g, b, a * 0.7f);
        buf.vertex(m, 0,  s, 0).color(r, g, b, a * 0.7f);
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    private static void drawSnowflake(Matrix4f m, Tessellator t, float sz, float r, float g, float b, float a) {
        float w = sz * 0.06f;
        for (int arm = 0; arm < 6; arm++) {
            float an = (float)(Math.PI * 2 * arm / 6);
            float c  = (float)Math.cos(an), s = (float)Math.sin(an);
            float pc = (float)Math.cos(an + Math.PI / 2), ps = (float)Math.sin(an + Math.PI / 2);
            BufferBuilder buf = t.begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
            buf.vertex(m,  pc * w,  ps * w, 0).color(r, g, b, a);
            buf.vertex(m, -pc * w, -ps * w, 0).color(r, g, b, a);
            buf.vertex(m, c * sz + pc * w, s * sz + ps * w, 0).color(r, g, b, a * 0.5f);
            buf.vertex(m, c * sz - pc * w, s * sz - ps * w, 0).color(r, g, b, a * 0.5f);
            BufferRenderer.drawWithGlobalProgram(buf.end());
        }
    }

    private static void drawFlame(Matrix4f m, Tessellator t, float sz, float r, float g, float b, float a) {
        BufferBuilder buf = t.begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        buf.vertex(m, 0, sz * 1.2f, 0).color(r, g * 0.8f, b * 0.3f, a);
        buf.vertex(m, -sz * 0.5f, 0, 0).color(r, g, b, a * 0.8f);
        buf.vertex(m, -sz * 0.2f, -sz * 0.3f, 0).color(r * 0.9f, g * 0.5f, b * 0.2f, a * 0.6f);
        buf.vertex(m,  0, -sz * 0.5f, 0).color(r * 0.7f, g * 0.3f, b * 0.1f, a * 0.4f);
        buf.vertex(m,  sz * 0.2f, -sz * 0.3f, 0).color(r * 0.9f, g * 0.5f, b * 0.2f, a * 0.6f);
        buf.vertex(m,  sz * 0.5f, 0, 0).color(r, g, b, a * 0.8f);
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    private static void drawSpiral(Matrix4f m, Tessellator t, float sz, float r, float g, float b, float a) {
        float w = sz * 0.05f;
        BufferBuilder buf = t.begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
        for (int i = 0; i <= 36; i++) {
            float ratio = i / 36f;
            float an    = ratio * (float)Math.PI * 4;
            float rd    = sz * ratio;
            float x = (float)Math.cos(an) * rd, y = (float)Math.sin(an) * rd;
            float px = (float)Math.cos(an + Math.PI / 2) * w;
            float py = (float)Math.sin(an + Math.PI / 2) * w;
            float fa = a * (1f - ratio * 0.5f);
            buf.vertex(m, x + px, y + py, 0).color(r, g, b, fa);
            buf.vertex(m, x - px, y - py, 0).color(r, g, b, fa);
        }
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    private static void drawCross(Matrix4f m, Tessellator t, float sz, float r, float g, float b, float a) {
        float w = sz * 0.08f;
        BufferBuilder buf = t.begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
        buf.vertex(m, -w, -sz, 0).color(r, g, b, a); buf.vertex(m, w, -sz, 0).color(r, g, b, a);
        buf.vertex(m, -w,  sz, 0).color(r, g, b, a); buf.vertex(m, w,  sz, 0).color(r, g, b, a);
        BufferRenderer.drawWithGlobalProgram(buf.end());
        buf = t.begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
        buf.vertex(m, -sz, -w, 0).color(r, g, b, a); buf.vertex(m, -sz, w, 0).color(r, g, b, a);
        buf.vertex(m,  sz, -w, 0).color(r, g, b, a); buf.vertex(m,  sz, w, 0).color(r, g, b, a);
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }
}