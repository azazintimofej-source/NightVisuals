package fun.nightvisuals.render.utils;

public class MathUtils {

    public static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    public static double smoothStep(double edge0, double edge1, double x) {
        if (x < edge0) return 0;
        if (x > edge1) return 1;
        double t = (x - edge0) / (edge1 - edge0);
        return t * t * (3 - 2 * t);
    }
}