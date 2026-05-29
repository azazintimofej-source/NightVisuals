package fun.nightvisuals.gui.utils;

import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.color.ColorUtils;
import fun.nightvisuals.render.font.UIFont;
import fun.nightvisuals.render.utils.MathUtils;
import fun.nightvisuals.render.utils.TransformUtils;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;

public final class GuiTextHelper {

    private GuiTextHelper() {}

    public static void drawLeft(DrawContext context, UIFont font, String text, float x, float baselineY, float scale, int color) {
        if (font == null || text == null) return;
        MatrixStack matrices = context.getMatrices();
        double[] p = TransformUtils.translate(new double[]{x, baselineY}, 0, -font.getHeight() * scale * 0.5);
        matrices.push();
        matrices.translate((float) p[0], (float) p[1], 0);
        matrices.scale(scale, scale, 1f);
        font.draw(context, text, 0, 0, color);
        matrices.pop();
    }

    public static void drawCentered(DrawContext context, UIFont font, String text, float centerX, float baselineY, float scale, int color) {
        if (font == null || text == null) return;
        float width = font.getWidth(text) * scale;
        drawLeft(context, font, text, centerX - width / 2f, baselineY, scale, color);
    }

    public static void drawGradient(DrawContext context, UIFont font, String text, float x, float baselineY, float scale, int from, int to) {
        if (font == null || text == null || text.isEmpty()) return;
        MatrixStack matrices = context.getMatrices();
        double[] p = TransformUtils.translate(new double[]{x, baselineY}, 0, -font.getHeight() * scale * 0.5);
        matrices.push();
        matrices.translate((float) p[0], (float) p[1], 0);
        matrices.scale(scale, scale, 1f);

        float cursor = 0f;
        int length = Math.max(1, text.length() - 1);
        for (int i = 0; i < text.length(); i++) {
            String ch = String.valueOf(text.charAt(i));
            float progress = (float) MathUtils.smoothStep(0.0, 1.0, i / (double) length);
            int color = ColorUtils.lerp(from, to, progress);
            font.draw(context, ch, cursor, 0, color);
            cursor += font.getWidth(ch);
        }
        matrices.pop();
    }

    public static void drawGradientCentered(DrawContext context, UIFont font, String text, float centerX, float baselineY, float scale, int from, int to) {
        if (font == null || text == null || text.isEmpty()) return;
        float width = font.getWidth(text) * scale;
        drawGradient(context, font, text, centerX - width / 2f, baselineY, scale, from, to);
    }

    public static float fitScale(UIFont font, String text, float maxWidth, float preferredScale, float minScale) {
        if (font == null || text == null || text.isEmpty()) return preferredScale;
        float rawWidth = font.getWidth(text) * preferredScale;
        if (rawWidth <= maxWidth) return preferredScale;
        return (float) Math.max(minScale, MathUtils.lerp(minScale, preferredScale, maxWidth / rawWidth));
    }

    public static int fade(int color, float alpha) {
        return Render.reAlpha(color, alpha);
    }
}