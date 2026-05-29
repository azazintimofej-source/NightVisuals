package fun.nightvisuals.render.utils;

public class TransformUtils {

    public static double[] translate(double[] point, double tx, double ty) {
        return new double[] { point[0] + tx, point[1] + ty };
    }

    public static double[] scale(double[] point, double sx, double sy) {
        return new double[] { point[0] * sx, point[1] * sy };
    }
}