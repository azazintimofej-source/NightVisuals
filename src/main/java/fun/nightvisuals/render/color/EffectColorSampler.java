package fun.nightvisuals.render.color;

public final class EffectColorSampler {
    private EffectColorSampler() {
    }

    public static int sample(int singleColor, float progress) {
        return ColorUtils.withAlpha(singleColor, 255);
    }

    public static int sample(int startColor, int endColor, float progress) {
        return ColorUtils.lerp(startColor, endColor, progress);
    }

    public static float red(int color) {
        return ColorUtils.redf(color);
    }

    public static float green(int color) {
        return ColorUtils.greenf(color);
    }

    public static float blue(int color) {
        return ColorUtils.bluef(color);
    }

    public static float alpha(int color) {
        return ColorUtils.alphaf(color);
    }
}
