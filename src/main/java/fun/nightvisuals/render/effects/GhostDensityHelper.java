package fun.nightvisuals.render.effects;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleUnaryOperator;

public final class GhostDensityHelper {
    private GhostDensityHelper() {
    }

    public static List<DensityPoint> densify(List<DensityPoint> source, DoubleUnaryOperator radiusResolver,
                                             float overlapFactor, float minStep, float maxStep, int maxSubdivisions) {
        if (source.size() < 2) {
            return source;
        }

        List<DensityPoint> result = new ArrayList<>(source.size() * 3);
        for (int i = 0; i < source.size() - 1; i++) {
            DensityPoint from = source.get(i);
            DensityPoint to = source.get(i + 1);
            if (i == 0) {
                result.add(from);
            }

            double fromRadius = radiusResolver.applyAsDouble(from.progress());
            double toRadius = radiusResolver.applyAsDouble(to.progress());
            float densityStep = clamp((float) (Math.min(fromRadius, toRadius) * overlapFactor), minStep, maxStep);
            double distance = distance(from, to);
            int subdivisions = Math.max(1, Math.min(maxSubdivisions, (int) Math.ceil(distance / densityStep)));

            for (int sub = 1; sub < subdivisions; sub++) {
                float t = sub / (float) subdivisions;
                result.add(interpolate(from, to, t));
            }
            result.add(to);
        }
        return result;
    }

    private static DensityPoint interpolate(DensityPoint from, DensityPoint to, float t) {
        return new DensityPoint(
                lerp(from.x(), to.x(), t),
                lerp(from.y(), to.y(), t),
                lerp(from.z(), to.z(), t),
                lerp(from.progress(), to.progress(), t)
        );
    }

    private static double distance(DensityPoint a, DensityPoint b) {
        double dx = a.x() - b.x();
        double dy = a.y() - b.y();
        double dz = a.z() - b.z();
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static double lerp(double from, double to, float t) {
        return from + (to - from) * t;
    }

    private static float lerp(float from, float to, float t) {
        return from + (to - from) * t;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    public record DensityPoint(double x, double y, double z, float progress) {
    }
}
