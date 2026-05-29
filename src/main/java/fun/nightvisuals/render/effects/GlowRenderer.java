package fun.nightvisuals.render.effects;

import fun.nightvisuals.render.color.ColorUtils;
import fun.nightvisuals.render.core.RenderContext;
import fun.nightvisuals.render.shader.ShaderRenderer;

public final class GlowRenderer {

    private GlowRenderer() {}

    public static void draw(RenderContext ctx,
                            float x, float y, float w, float h,
                            float radius, int color,
                            float glowSize, float intensity) {
        ShaderRenderer.drawGlow(ctx, x, y, w, h, radius, color, glowSize, intensity);
    }

    public static void drawPulsing(RenderContext ctx,
                                   float x, float y, float w, float h,
                                   float radius, int color,
                                   float glowSize, float intensity,
                                   float time, float speed,
                                   float minAlpha, float maxAlpha) {
        float t     = 0.5f + 0.5f * (float) Math.sin(time * speed);
        float alpha = minAlpha + (maxAlpha - minAlpha) * t;
        int   c     = ColorUtils.withAlpha(color, alpha);
        draw(ctx, x, y, w, h, radius, c, glowSize, intensity);
    }

    public static void drawRainbow(RenderContext ctx,
                                   float x, float y, float w, float h,
                                   float radius,
                                   float glowSize, float intensity,
                                   float time, float speed) {
        float hue = (time * speed * 60f) % 360f;
        int color = ColorUtils.fromHSV(hue, 1f, 1f, 0.8f);
        draw(ctx, x, y, w, h, radius, color, glowSize, intensity);
    }

    public static void drawSoft(RenderContext ctx,
                                float x, float y, float w, float h,
                                float radius, int color, float glowSize) {
        int adjusted = ColorUtils.multiplyAlpha(color, 0.7f);
        draw(ctx, x, y, w, h, radius, adjusted, glowSize * 1.2f, 3.0f);
    }
}