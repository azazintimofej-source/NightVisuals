package fun.nightvisuals.render.effects.customworld;

import java.awt.Color;

public final class ShapeResolver {

    private ShapeResolver() {}

    public static boolean usesPureShaderShape(String shape) {
        return switch (shape) {
            case "Круг", "Квадрат", "Доллар", "Молния", "Куб", "Ромб", "Снежинка", "Пламя", "Спираль", "Крест" -> true;
            default -> false;
        };
    }

    public static boolean usesCenterGlowGlyph(String shape) {
        return shape.equals("Сердце") || shape.equals("Звезда");
    }

    public static int resolveShaderShape(String shape) {
        return switch (shape) {
            case "Круг" -> 0;
            case "Квадрат" -> 1;
            case "Сердце" -> 2;
            case "Звезда" -> 3;
            case "Доллар" -> 4;
            case "Молния" -> 5;
            case "Куб" -> 6;
            case "Ромб" -> 7;
            case "Снежинка" -> 8;
            case "Пламя" -> 9;
            case "Спираль" -> 10;
            case "Крест" -> 11;
            default -> 0;
        };
    }

    public static float resolveShaderSize(String shape, float particleSize) {
        return switch (shape) {
            case "Круг" -> particleSize * 0.98f;
            case "Квадрат" -> particleSize * 0.92f;
            case "Сердце" -> particleSize * 0.98f;
            case "Звезда" -> particleSize * 0.98f;
            case "Доллар" -> particleSize * 1.05f;
            case "Молния" -> particleSize * 1.08f;
            case "Куб" -> particleSize * 0.95f;
            case "Ромб" -> particleSize * 0.96f;
            case "Снежинка" -> particleSize * 1.02f;
            case "Пламя" -> particleSize * 1.05f;
            case "Спираль" -> particleSize * 1.00f;
            case "Крест" -> particleSize * 0.98f;
            default -> particleSize;
        };
    }

    public static float resolveGlowIntensity(String shape) {
        return switch (shape) {
            case "Круг" -> 0.1f;
            case "Квадрат" -> 0.14f;
            case "Сердце" -> 0.2f;
            case "Звезда" -> 0.22f;
            case "Доллар" -> 0.18f;
            case "Молния" -> 0.24f;
            case "Куб" -> 0.16f;
            case "Ромб" -> 0.12f;
            case "Снежинка" -> 0.20f;
            case "Пламя" -> 0.26f;
            case "Спираль" -> 0.22f;
            case "Крест" -> 0.18f;
            default -> 0.12f;
        };
    }

    public static float resolveAuraSize(String shape, float particleSize) {
        return switch (shape) {
            case "Круг" -> particleSize * 1.12f;
            case "Сердце" -> particleSize * 1.05f;
            case "Звезда" -> particleSize * 1.08f;
            case "Доллар" -> particleSize * 1.15f;
            case "Молния" -> particleSize * 1.18f;
            case "Куб" -> particleSize * 1.10f;
            case "Ромб" -> particleSize * 1.08f;
            case "Снежинка" -> particleSize * 1.14f;
            case "Пламя" -> particleSize * 1.16f;
            case "Спираль" -> particleSize * 1.12f;
            case "Крест" -> particleSize * 1.10f;
            default -> particleSize;
        };
    }

    public static float resolveAuraGlow(String shape) {
        return switch (shape) {
            case "Круг" -> 0.14f;
            case "Сердце" -> 0.18f;
            case "Звезда" -> 0.22f;
            case "Доллар" -> 0.20f;
            case "Молния" -> 0.26f;
            case "Куб" -> 0.18f;
            case "Ромб" -> 0.16f;
            case "Снежинка" -> 0.22f;
            case "Пламя" -> 0.28f;
            case "Спираль" -> 0.24f;
            case "Крест" -> 0.20f;
            default -> 0.12f;
        };
    }

    public static float resolveAuraAlpha(String shape) {
        return switch (shape) {
            case "Круг" -> 0.4f;
            case "Квадрат" -> 0.3f;
            case "Сердце" -> 0.38f;
            case "Звезда" -> 0.42f;
            case "Доллар" -> 0.35f;
            case "Молния" -> 0.40f;
            case "Куб" -> 0.32f;
            case "Ромб" -> 0.36f;
            case "Снежинка" -> 0.38f;
            case "Пламя" -> 0.42f;
            case "Спираль" -> 0.40f;
            case "Крест" -> 0.36f;
            default -> 0.22f;
        };
    }

    public static boolean hasDarkColor(Color c1, Color c2) {
        int b1 = c1.getRed() + c1.getGreen() + c1.getBlue();
        int b2 = c2.getRed() + c2.getGreen() + c2.getBlue();
        return b1 <= 50 || b2 <= 50;
    }

    public static int interpolateColor(int start, int end, float progress) {
        int sr = (start >> 16) & 0xFF, sg = (start >> 8) & 0xFF, sb = start & 0xFF;
        int er = (end >> 16) & 0xFF, eg = (end >> 8) & 0xFF, eb = end & 0xFF;
        int r = (int) (sr + (er - sr) * progress);
        int g = (int) (sg + (eg - sg) * progress);
        int b = (int) (sb + (eb - sb) * progress);
        return (Math.max(0, Math.min(255, r)) << 16)
                | (Math.max(0, Math.min(255, g)) << 8)
                | Math.max(0, Math.min(255, b));
    }
}
