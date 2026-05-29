package fun.nightvisuals.render;

import fun.nightvisuals.render.color.ColorUtils;
import fun.nightvisuals.render.core.RenderContext;
import fun.nightvisuals.render.effects.ScissorStack;
import fun.nightvisuals.render.effects.ShadowRenderer;
import fun.nightvisuals.render.shapes.OutlineRenderer;
import fun.nightvisuals.render.shapes.RectRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;

public final class Render {

    private static final ThreadLocal<DrawContext> currentDrawContext = new ThreadLocal<>();

    private Render() {}

    public static RenderContext ctx(DrawContext dc) {
        return RenderContext.of(dc);
    }

    public static RenderContext ctx(MatrixStack ms) {
        DrawContext dc = currentDrawContext.get();
        if (dc != null && dc.getMatrices() == ms) {
            return RenderContext.of(dc);
        }
        return RenderContext.of(ms);
    }

    public static void rect(DrawContext dc, float x, float y, float w, float h, int color) {
        rect(ctx(dc), x, y, w, h, color);
    }

    public static void rect(MatrixStack ms, float x, float y, float w, float h, int color) {
        rect(ctx(ms), x, y, w, h, color);
    }

    public static void roundedRect(DrawContext dc, float x, float y, float w, float h, float radius, int color) {
        roundedRect(ctx(dc), x, y, w, h, radius, color);
    }

    public static void roundedRect(MatrixStack ms, float x, float y, float w, float h, float radius, int color) {
        roundedRect(ctx(ms), x, y, w, h, radius, color);
    }

    public static void roundedGradient(DrawContext dc, float x, float y, float w, float h,
                                       float radius, int colorTop, int colorBottom) {
        roundedGradient(ctx(dc), x, y, w, h, radius, colorTop, colorBottom);
    }

    public static void roundedGradient(MatrixStack ms, float x, float y, float w, float h,
                                       float radius, int colorTop, int colorBottom) {
        roundedGradient(ctx(ms), x, y, w, h, radius, colorTop, colorBottom);
    }

    public static void roundedCornerGradient(DrawContext dc, float x, float y, float w, float h, float radius,
                                             int colorTL, int colorTR, int colorBL, int colorBR) {
        roundedCornerGradient(ctx(dc), x, y, w, h, radius, colorTL, colorTR, colorBL, colorBR);
    }

    public static void roundedCornerGradient(MatrixStack ms, float x, float y, float w, float h, float radius,
                                             int colorTL, int colorTR, int colorBL, int colorBR) {
        roundedCornerGradient(ctx(ms), x, y, w, h, radius, colorTL, colorTR, colorBL, colorBR);
    }

    public static void roundedBorder(DrawContext dc, float x, float y, float w, float h,
                                     float radius, float thickness, int color) {
        roundedBorder(ctx(dc), x, y, w, h, radius, thickness, color);
    }

    public static void roundedBorder(MatrixStack ms, float x, float y, float w, float h,
                                     float radius, float thickness, int color) {
        roundedBorder(ctx(ms), x, y, w, h, radius, thickness, color);
    }

    public static void roundedRectWithBorder(DrawContext dc, float x, float y, float w, float h,
                                             float radius, float thickness, int bgColor, int borderColor) {
        roundedRectWithBorder(ctx(dc), x, y, w, h, radius, thickness, bgColor, borderColor);
    }

    public static void roundedRectWithBorder(MatrixStack ms, float x, float y, float w, float h,
                                             float radius, float thickness, int bgColor, int borderColor) {
        roundedRectWithBorder(ctx(ms), x, y, w, h, radius, thickness, bgColor, borderColor);
    }

    public static void line(DrawContext dc, float x1, float y1, float x2, float y2, float width, int color) {
        line(ctx(dc), x1, y1, x2, y2, width, color);
    }

    public static void line(MatrixStack ms, float x1, float y1, float x2, float y2, float width, int color) {
        line(ctx(ms), x1, y1, x2, y2, width, color);
    }

    public static void shadow(DrawContext dc, float x, float y, float w, float h, float radius) {
        shadow(ctx(dc), x, y, w, h, radius);
    }

    public static void shadow(MatrixStack ms, float x, float y, float w, float h, float radius) {
        shadow(ctx(ms), x, y, w, h, radius);
    }

    public static void shadow(DrawContext dc, float x, float y, float w, float h, float radius, int color) {
        shadow(ctx(dc), x, y, w, h, radius, color);
    }

    public static void shadow(MatrixStack ms, float x, float y, float w, float h, float radius, int color) {
        shadow(ctx(ms), x, y, w, h, radius, color);
    }

    public static void roundedRectRing(DrawContext dc, float x, float y, float w, float h,
                                       float r, float thickness, int ringColor) {
        roundedRect(dc, x, y, w, h, r, ringColor);
        roundedRect(dc, x + thickness, y + thickness, w - thickness * 2, h - thickness * 2,
                Math.max(0, r - thickness), 0);
    }

    public static void roundedRectRing(MatrixStack ms, float x, float y, float w, float h,
                                       float r, float thickness, int ringColor) {
        roundedRect(ms, x, y, w, h, r, ringColor);
        roundedRect(ms, x + thickness, y + thickness, w - thickness * 2, h - thickness * 2,
                Math.max(0, r - thickness), 0);
    }

    /** Fill with {@code bg}, then draw a {@code ringColor} ring on top (punch-through center). */
    public static void roundedRectWithRing(DrawContext dc, float x, float y, float w, float h,
                                           float r, float thickness, int ringColor, int bgColor) {
        roundedRect(dc, x, y, w, h, r, bgColor);
        roundedRectRing(dc, x, y, w, h, r, thickness, ringColor);
    }

    public static void roundedRectWithRing(MatrixStack ms, float x, float y, float w, float h,
                                           float r, float thickness, int ringColor, int bgColor) {
        roundedRect(ms, x, y, w, h, r, bgColor);
        roundedRectRing(ms, x, y, w, h, r, thickness, ringColor);
    }

    public static void beginScissor(double x, double y, double w, double h) {
        ScissorStack.push(x, y, w, h);
    }

    /** Alias for {@link #withAlpha(int, float)} — same as legacy {@code reAlpha}. */
    public static int reAlpha(int color, float alpha) {
        return withAlpha(color, alpha);
    }

    public static void rect(RenderContext ctx, float x, float y, float w, float h, int color) {
        RectRenderer.fill(ctx, x, y, w, h, color);
    }

    public static void roundedRect(RenderContext ctx,
                                   float x, float y, float w, float h,
                                   float radius, int color) {
        RectRenderer.rounded(ctx, x, y, w, h, radius, color);
    }

    public static void roundedGradient(RenderContext ctx,
                                       float x, float y, float w, float h,
                                       float radius, int colorTop, int colorBottom) {
        RectRenderer.roundedGradient(ctx, x, y, w, h, radius, colorTop, colorBottom);
    }

    public static void roundedCornerGradient(RenderContext ctx,
                                             float x, float y, float w, float h,
                                             float radius,
                                             int colorTL, int colorTR,
                                             int colorBL, int colorBR) {
        RectRenderer.roundedCornerGradient(ctx, x, y, w, h, radius,
                colorTL, colorTR, colorBL, colorBR);
    }

    public static void roundedBorder(RenderContext ctx,
                                     float x, float y, float w, float h,
                                     float radius, float thickness, int color) {
        OutlineRenderer.roundedOutline(ctx, x, y, w, h, radius, thickness, color);
    }

    public static void roundedRectWithBorder(RenderContext ctx,
                                             float x, float y, float w, float h,
                                             float radius, float thickness,
                                             int bgColor, int borderColor) {
        OutlineRenderer.roundedWithBorder(ctx, x, y, w, h, radius, thickness, bgColor, borderColor);
    }

    public static void line(RenderContext ctx,
                            float x1, float y1, float x2, float y2,
                            float width, int color) {
        OutlineRenderer.line(ctx, x1, y1, x2, y2, width, color);
    }

    public static void shadow(RenderContext ctx,
                              float x, float y, float w, float h,
                              float radius) {
        ShadowRenderer.draw(ctx, x, y, w, h, radius);
    }

    public static void shadow(RenderContext ctx,
                              float x, float y, float w, float h,
                              float radius, int color) {
        ShadowRenderer.draw(ctx, x, y, w, h, radius, color);
    }

    public static void beginScissor(float x, float y, float w, float h) {
        ScissorStack.push(x, y, w, h);
    }

    public static void endScissor() {
        ScissorStack.pop();
    }

    public static void scissor(float x, float y, float w, float h, Runnable body) {
        ScissorStack.with(x, y, w, h, body);
    }

    public static int withAlpha(int color, float alpha) {
        return ColorUtils.withAlpha(color, alpha);
    }

    public static int lerpColor(int from, int to, float t) {
        return ColorUtils.lerp(from, to, t);
    }

    public static void setCurrentDrawContext(DrawContext dc) {
        currentDrawContext.set(dc);
    }

    public static void clearCurrentDrawContext() {
        currentDrawContext.remove();
    }
}
