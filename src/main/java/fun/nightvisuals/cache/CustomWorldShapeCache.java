package fun.nightvisuals.cache;

public final class CustomWorldShapeCache {

    private static final int CIRCLE_SEGMENTS = 20;
    private static final int STAR_SEGMENTS = 10;

    public static final float[] CIRCLE_OUTER = createRadial(CIRCLE_SEGMENTS, 1.8f, 1.8f);
    public static final float[] CIRCLE_CORE = createRadial(CIRCLE_SEGMENTS, 1.0f, 1.0f);
    public static final float[] HEART_OUTER = createHeart(CIRCLE_SEGMENTS, 1.5f);
    public static final float[] HEART_CORE = createHeart(CIRCLE_SEGMENTS, 1.0f);
    public static final float[] STAR_OUTER = createStar(STAR_SEGMENTS, 1.8f, 0.8f);
    public static final float[] STAR_CORE = createStar(STAR_SEGMENTS, 1.0f, 0.45f);

    private CustomWorldShapeCache() {
    }

    @SuppressWarnings("SameParameterValue")
    private static float[] createRadial(int segments, float xScale, float yScale) {
        float[] points = new float[(segments + 1) * 2];
        for (int i = 0; i <= segments; i++) {
            float angle = (float) (i * Math.PI * 2.0 / segments);
            int idx = i * 2;
            points[idx] = (float) Math.cos(angle) * xScale;
            points[idx + 1] = (float) Math.sin(angle) * yScale;
        }
        return points;
    }

    @SuppressWarnings("SameParameterValue")
    private static float[] createHeart(int segments, float scale) {
        float[] points = new float[(segments + 1) * 2];
        for (int i = 0; i <= segments; i++) {
            float t = (float) (i * Math.PI * 2.0 / segments);
            int idx = i * 2;
            points[idx] = ((float) (16 * Math.pow(Math.sin(t), 3)) / 16f) * scale;
            points[idx + 1] = (-(float) (13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t)) / 16f) * scale;
        }
        return points;
    }

    @SuppressWarnings("SameParameterValue")
    private static float[] createStar(int segments, float outerRadius, float innerRadius) {
        float[] points = new float[(segments + 1) * 2];
        for (int i = 0; i <= segments; i++) {
            float angle = (float) (i * Math.PI / 5.0) - (float) (Math.PI / 2.0);
            float radius = (i % 2 == 0) ? outerRadius : innerRadius;
            int idx = i * 2;
            points[idx] = (float) Math.cos(angle) * radius;
            points[idx + 1] = (float) Math.sin(angle) * radius;
        }
        return points;
    }
}