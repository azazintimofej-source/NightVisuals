package fun.nightvisuals.render.shapes;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.render.color.ColorUtils;
import fun.nightvisuals.render.core.RenderContext;
import fun.nightvisuals.render.core.VertexHelper;
import fun.nightvisuals.render.shader.ShaderRenderer;

public final class OutlineRenderer {

    private OutlineRenderer() {}

    public static void roundedOutline(RenderContext ctx,
                                      float x, float y, float w, float h,
                                      float radius, float thickness, int color) {
        ShaderRenderer.drawRoundedWithBorder(ctx, x, y, w, h, radius,
                ColorUtils.TRANSPARENT, thickness, color);
    }

    public static void roundedWithBorder(RenderContext ctx,
                                         float x, float y, float w, float h,
                                         float radius, float thickness,
                                         int bgColor, int borderColor) {
        if (ctx.getDrawContext() != null) {
            RectRenderer.rounded(ctx, x, y, w, h, radius, borderColor);
            RectRenderer.rounded(ctx, x + thickness, y + thickness,
                    w - thickness * 2, h - thickness * 2,
                    Math.max(0, radius - thickness), bgColor);
        } else {
            ShaderRenderer.drawRoundedWithBorder(ctx, x, y, w, h, radius,
                    bgColor, thickness, borderColor);
        }
    }

    public static void line(RenderContext ctx,
                            float x1, float y1, float x2, float y2,
                            float width, int color) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.lineWidth(width);

        VertexHelper.drawLine(ctx.getMatrix(), x1, y1, x2, y2,
                ColorUtils.redf(color), ColorUtils.greenf(color),
                ColorUtils.bluef(color), ColorUtils.alphaf(color));

        RenderSystem.disableBlend();
    }
}