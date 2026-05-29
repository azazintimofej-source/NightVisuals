package fun.nightvisuals.render.color;

import net.minecraft.util.math.MathHelper;

public final class ColorUtils {

    private ColorUtils() {}

    public static int alpha(int color) { return (color >> 24) & 0xFF; }
    public static int red  (int color) { return (color >> 16) & 0xFF; }
    public static int green(int color) { return (color >>  8) & 0xFF; }
    public static int blue (int color) { return  color        & 0xFF; }

    public static float alphaf(int color) { return alpha(color) / 255f; }
    public static float redf  (int color) { return red  (color) / 255f; }
    public static float greenf(int color) { return green(color) / 255f; }
    public static float bluef (int color) { return blue (color) / 255f; }

    public static int of(int a, int r, int g, int b) {
        return ((a & 0xFF) << 24) | ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
    }

    public static int ofRGB(int r, int g, int b) {
        return of(255, r, g, b);
    }

    public static int ofFloat(float a, float r, float g, float b) {
        return of((int)(a * 255), (int)(r * 255), (int)(g * 255), (int)(b * 255));
    }

    public static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (MathHelper.clamp(alpha, 0, 255) << 24);
    }

    public static int withAlpha(int color, float alpha) {
        return withAlpha(color, (int)(alpha * 255f));
    }

    public static int multiplyAlpha(int color, float factor) {
        return withAlpha(color, (int)(alpha(color) * MathHelper.clamp(factor, 0f, 1f)));
    }

    public static int lerp(int from, int to, float t) {
        t = MathHelper.clamp(t, 0f, 1f);
        int a = (int) MathHelper.lerp(t, alpha(from), alpha(to));
        int r = (int) MathHelper.lerp(t, red  (from), red  (to));
        int g = (int) MathHelper.lerp(t, green(from), green(to));
        int b = (int) MathHelper.lerp(t, blue (from), blue (to));
        return of(a, r, g, b);
    }

    public static int lerpLinear(int from, int to, float t) {
        t = MathHelper.clamp(t, 0f, 1f);
        float rf = (float) Math.sqrt(MathHelper.lerp(t, sq(redf(from)),   sq(redf(to))));
        float gf = (float) Math.sqrt(MathHelper.lerp(t, sq(greenf(from)), sq(greenf(to))));
        float bf = (float) Math.sqrt(MathHelper.lerp(t, sq(bluef(from)),  sq(bluef(to))));
        float af = MathHelper.lerp(t, alphaf(from), alphaf(to));
        return ofFloat(af, rf, gf, bf);
    }

    private static float sq(float v) { return v * v; }

    public static int fromHSV(float h, float s, float v) {
        return fromHSV(h, s, v, 1f);
    }

    public static int fromHSV(float h, float s, float v, float a) {
        h = ((h % 360f) + 360f) % 360f;
        int   hi = (int)(h / 60f) % 6;
        float f  = h / 60f - (int)(h / 60f);
        float p  = v * (1 - s);
        float q  = v * (1 - f * s);
        float t  = v * (1 - (1 - f) * s);
        float r, g, b;
        switch (hi) {
            case 0: r = v; g = t; b = p; break;
            case 1: r = q; g = v; b = p; break;
            case 2: r = p; g = v; b = t; break;
            case 3: r = p; g = q; b = v; break;
            case 4: r = t; g = p; b = v; break;
            default: r = v; g = p; b = q; break;
        }
        return ofFloat(a, r, g, b);
    }

    public static float[] toHSV(int color) {
        float r = redf(color), g = greenf(color), b = bluef(color);
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float delta = max - min;
        float h = 0, s = (max == 0 ? 0 : delta / max), v = max;
        if (delta != 0) {
            if      (max == r) h = 60 * (((g - b) / delta) % 6);
            else if (max == g) h = 60 * ((b - r) / delta + 2);
            else               h = 60 * ((r - g) / delta + 4);
            if (h < 0) h += 360;
        }
        return new float[]{h, s, v};
    }

    public static int fromHSL(float h, float s, float l) {
        return fromHSL(h, s, l, 1f);
    }

    public static int fromHSL(float h, float s, float l, float a) {
        float c = (1 - Math.abs(2 * l - 1)) * s;
        float x = c * (1 - Math.abs((h / 60f) % 2 - 1));
        float m = l - c / 2f;
        h = ((h % 360) + 360) % 360;
        float r, g, b;
        if      (h < 60)  { r = c; g = x; b = 0; }
        else if (h < 120) { r = x; g = c; b = 0; }
        else if (h < 180) { r = 0; g = c; b = x; }
        else if (h < 240) { r = 0; g = x; b = c; }
        else if (h < 300) { r = x; g = 0; b = c; }
        else              { r = c; g = 0; b = x; }
        return ofFloat(a, r + m, g + m, b + m);
    }

    public static int brighten(int color, float amount) {
        float[] hsv = toHSV(color);
        return fromHSV(hsv[0], hsv[1], MathHelper.clamp(hsv[2] + amount, 0f, 1f), alphaf(color));
    }

    public static int darken(int color, float amount) {
        return brighten(color, -amount);
    }

    public static int saturate(int color, float amount) {
        float[] hsv = toHSV(color);
        return fromHSV(hsv[0], MathHelper.clamp(hsv[1] + amount, 0f, 1f), hsv[2], alphaf(color));
    }

    public static int desaturate(int color, float amount) {
        return saturate(color, -amount);
    }

    public static int rotate(int color, float degrees) {
        float[] hsv = toHSV(color);
        return fromHSV(hsv[0] + degrees, hsv[1], hsv[2], alphaf(color));
    }

    public static int invert(int color) {
        return of(alpha(color), 255 - red(color), 255 - green(color), 255 - blue(color));
    }

    public static int rainbow(float t) {
        return fromHSV(t * 360f, 1f, 1f);
    }

    public static int rainbow(float t, float alpha) {
        return fromHSV(t * 360f, 1f, 1f, alpha);
    }

    public static int pulse(int color, float time, float speed) {
        float a = 0.5f + 0.5f * (float) Math.sin(time * speed);
        return withAlpha(color, alphaf(color) * a);
    }

    public static int overlay(int base, int top) {
        float at = alphaf(top);
        float ab = alphaf(base) * (1f - at);
        float ao = at + ab;
        if (ao < 0.001f) return TRANSPARENT;
        float r = (redf(top)   * at + redf(base)   * ab) / ao;
        float g = (greenf(top) * at + greenf(base) * ab) / ao;
        float b = (bluef(top)  * at + bluef(base)  * ab) / ao;
        return ofFloat(ao, r, g, b);
    }

    public static String toHex(int color) {
        return String.format("#%08X", color);
    }

    public static int fromHex(String hex) {
        hex = hex.replace("#", "");
        return (int) Long.parseLong(hex, 16);
    }

    public static final int TRANSPARENT = 0x00000000;
    public static final int BLACK       = 0xFF000000;
    public static final int WHITE       = 0xFFFFFFFF;
    public static final int RED         = 0xFFFF4444;
    public static final int GREEN       = 0xFF44FF44;
    public static final int BLUE        = 0xFF4488FF;
    public static final int YELLOW      = 0xFFFFEE44;
    public static final int ORANGE      = 0xFFFF8844;
    public static final int PURPLE      = 0xFFAA44FF;
    public static final int CYAN        = 0xFF44FFEE;
    public static final int PINK        = 0xFFFF44AA;
}