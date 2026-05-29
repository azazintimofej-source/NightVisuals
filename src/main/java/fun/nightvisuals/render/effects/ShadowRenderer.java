package fun.nightvisuals.render.effects;

import fun.nightvisuals.render.color.ColorUtils;
import fun.nightvisuals.render.core.RenderContext;
import fun.nightvisuals.render.shader.ShaderRenderer;
import fun.nightvisuals.render.shapes.RectRenderer;

public final class ShadowRenderer {

    private ShadowRenderer() {}

    private static final int   DEFAULT_LAYERS = 6;
    private static final float DEFAULT_SPREAD = 2.5f;
    private static final float BASE_ALPHA     = 0.18f;
    private static final float ALPHA_DECAY    = 0.02f;

    public static void draw(RenderContext ctx,
                            float x, float y, float w, float h,
                            float radius) {
        draw(ctx, x, y, w, h, radius, 0xFF000000, DEFAULT_LAYERS, DEFAULT_SPREAD);
    }

    public static void draw(RenderContext ctx,
                            float x, float y, float w, float h,
                            float radius, int color) {
        draw(ctx, x, y, w, h, radius, color, DEFAULT_LAYERS, DEFAULT_SPREAD);
    }

    public static void draw(RenderContext ctx,
                            float x, float y, float w, float h,
                            float radius, int color,
                            int layers, float spread) {
        float totalSpread = layers * spread;
        float baseAlpha = ColorUtils.alphaf(color);
        float alpha = baseAlpha * BASE_ALPHA * layers * 0.5f;
        if (alpha <= 0f) return;

        int shadowColor = ColorUtils.withAlpha(color, Math.min(1f, alpha));
        ShaderRenderer.drawGlow(ctx, x, y, w, h, radius, shadowColor, totalSpread, 4f);
    }

    public static void drawDirectional(RenderContext ctx,
                                       float x, float y, float w, float h,
                                       float radius,
                                       float offsetX, float offsetY,
                                       float blur, int color) {
        int layers = Math.max(1, (int)(blur * 0.8f));
        float baseAlpha = ColorUtils.alphaf(color);

        for (int i = layers; i > 0; i--) {
            float t     = (float) i / layers;
            float alpha = baseAlpha * (0.15f - t * 0.10f);
            if (alpha <= 0) continue;
            float off = (layers - i) * (blur / layers);
            RectRenderer.rounded(ctx,
                    x + offsetX - off * 0.5f,
                    y + offsetY + off * 0.2f,
                    w + off, h + off,
                    radius + off * 0.3f,
                    ColorUtils.withAlpha(color, alpha));
        }
    }

    public static void drawElevation(RenderContext ctx,
                                     float x, float y, float w, float h,
                                     float radius, int elevation) {
        elevation = Math.max(1, Math.min(24, elevation));
        float spread = elevation * 0.8f;
        float blur   = elevation * 2f;
        float dy     = elevation * 0.5f;

        drawDirectional(ctx, x, y, w, h, radius, 0, 0, blur, 0x26000000);
        drawDirectional(ctx, x, y, w, h, radius, 0, dy, spread, 0x40000000);
    }

    public static void drawGlowShadow(RenderContext ctx,
                                      float x, float y, float w, float h,
                                      float radius, int color, float size) {
        draw(ctx, x, y, w, h, radius, color, 8, size * 0.5f);
    }
}