package fun.nightvisuals.render.shapes;

import fun.nightvisuals.render.core.RenderContext;
import fun.nightvisuals.render.shader.ShaderRenderer;

public final class RectRenderer {

    private RectRenderer() {}

    public static void fill(RenderContext ctx, float x, float y, float w, float h, int color) {
        if (ctx.getDrawContext() != null) {
            ctx.getDrawContext().fill((int) x, (int) y, (int) (x + w), (int) (y + h), color);
        }
    }

    public static void rounded(RenderContext ctx,
                               float x, float y, float w, float h,
                               float radius, int color) {
        ShaderRenderer.drawRounded(ctx, x, y, w, h, radius, color);
    }

    public static void roundedGradient(RenderContext ctx,
                                       float x, float y, float w, float h,
                                       float radius,
                                       int colorTop, int colorBottom) {
        ShaderRenderer.drawRoundedGradient(ctx, x, y, w, h, radius, colorTop, colorBottom, 0f);
    }

    public static void roundedCornerGradient(RenderContext ctx,
                                             float x, float y, float w, float h,
                                             float radius,
                                             int colorTL, int colorTR,
                                             int colorBL, int colorBR) {
        ShaderRenderer.drawRoundedCornerGradient(ctx, x, y, w, h, radius,
                colorTL, colorTR, colorBL, colorBR);
    }
}