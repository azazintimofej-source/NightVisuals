package fun.nightvisuals.render.effects.killeffects;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.gl.ShaderProgramKeys;
import org.joml.Matrix4f;

import java.awt.Color;

public final class KillEffectRenderUtil {

    private KillEffectRenderUtil() {}

    public static float easeOutCubic(float t) {
        float inv = 1f - t;
        return 1f - inv * inv * inv;
    }

    public static float easeInQuad(float t) {
        return t * t;
    }

    public static int lerpColor(Color c1, Color c2, float p) {
        p = Math.min(1f, Math.max(0f, p));
        int r = (int)(c1.getRed()   + (c2.getRed()   - c1.getRed())   * p);
        int g = (int)(c1.getGreen() + (c2.getGreen() - c1.getGreen()) * p);
        int b = (int)(c1.getBlue()  + (c2.getBlue()  - c1.getBlue())  * p);
        int a = (int)(c1.getAlpha() + (c2.getAlpha() - c1.getAlpha()) * p);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static float rOf(int packed) { return ((packed >> 16) & 0xFF) / 255f; }
    public static float gOf(int packed) { return ((packed >>  8) & 0xFF) / 255f; }
    public static float bOf(int packed) { return ( packed        & 0xFF) / 255f; }
    public static float aOf(int packed) { return ((packed >> 24) & 0xFF) / 255f; }

    public static Color unpack(int packed) {
        return new Color((packed >> 16) & 0xFF, (packed >> 8) & 0xFF, packed & 0xFF, (packed >> 24) & 0xFF);
    }

    public static void additiveColor(float r, float g, float b, float[] out) {
        float sum = r + g + b;
        if (sum < 0.25f) {
            float boost = (0.25f - sum) * 0.4f;
            r += boost; g += boost; b += boost;
        }
        out[0] = r; out[1] = g; out[2] = b;
    }

    public static int ensureVisible(int packed) {
        int r = (packed >> 16) & 0xFF;
        int g = (packed >>  8) & 0xFF;
        int b =  packed        & 0xFF;
        int a = (packed >> 24) & 0xFF;
        if (r + g + b < 80) { r = Math.min(255, r + 50); g = Math.min(255, g + 50); b = Math.min(255, b + 50); }
        r = Math.max(30, r); g = Math.max(30, g); b = Math.max(30, b);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static void drawBuf(BufferBuilder buf) {
        try {
            RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
            BufferRenderer.drawWithGlobalProgram(buf.end());
        } catch (Exception ignored) {}
    }

    public static void batchFan(BufferBuilder buf, Matrix4f m,
                                float cx, float cy, float radius,
                                float cr, float cg, float cb, float ca,
                                float er, float eg, float eb, float ea,
                                int segments) {
        for (int i = 0; i < segments; i++) {
            float a1 = (float)(i       * Math.PI * 2.0 / segments);
            float a2 = (float)((i + 1) * Math.PI * 2.0 / segments);
            buf.vertex(m, cx, cy, 0).color(cr, cg, cb, ca);
            buf.vertex(m, cx + (float)Math.cos(a1) * radius, cy + (float)Math.sin(a1) * radius, 0).color(er, eg, eb, ea);
            buf.vertex(m, cx + (float)Math.cos(a2) * radius, cy + (float)Math.sin(a2) * radius, 0).color(er, eg, eb, ea);
        }
    }

    public static void batchRing(BufferBuilder buf, Matrix4f m,
                                 float radius, float width,
                                 float r, float g, float b, float alpha,
                                 int segments) {
        for (int i = 0; i < segments; i++) {
            float a1 = (float)(i       * Math.PI * 2.0 / segments);
            float a2 = (float)((i + 1) * Math.PI * 2.0 / segments);
            float c1x = (float)Math.cos(a1), s1 = (float)Math.sin(a1);
            float c2x = (float)Math.cos(a2), s2 = (float)Math.sin(a2);
            buf.vertex(m, c1x * (radius + width), s1 * (radius + width), 0).color(r, g, b, 0f);
            buf.vertex(m, c1x * radius,            s1 * radius,            0).color(r, g, b, alpha);
            buf.vertex(m, c2x * radius,            s2 * radius,            0).color(r, g, b, alpha);
            buf.vertex(m, c1x * (radius + width), s1 * (radius + width), 0).color(r, g, b, 0f);
            buf.vertex(m, c2x * radius,            s2 * radius,            0).color(r, g, b, alpha);
            buf.vertex(m, c2x * (radius + width), s2 * (radius + width), 0).color(r, g, b, 0f);
        }
    }
}