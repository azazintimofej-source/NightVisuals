package fun.nightvisuals.cache;

import fun.nightvisuals.render.effects.GhostDensityHelper;

import java.util.List;
import java.util.function.DoubleUnaryOperator;

public final class GhostDensityCache {

    private static final int MAX_CACHED = 32;
    private static final long CACHE_TTL_NS = 50_000_000L;

    private static final float[][] cachedPoints = new float[MAX_CACHED][];
    private static final long[] cachedTime = new long[MAX_CACHED];
    private static final int[] cachedHash = new int[MAX_CACHED];
    private static int cacheIndex = 0;

    private GhostDensityCache() {}

    // Кэширование
    public static float[] getOrCompute(List<GhostDensityHelper.DensityPoint> source,
                                       DoubleUnaryOperator radiusResolver,
                                       float overlapFactor, float minStep, float maxStep,
                                       int maxSubdivisions, int hashKey) {
        long now = System.nanoTime();

        for (int i = 0; i < MAX_CACHED; i++) {
            if (cachedHash[i] == hashKey && cachedPoints[i] != null
                    && (now - cachedTime[i]) < CACHE_TTL_NS) {
                return cachedPoints[i];
            }
        }

        List<GhostDensityHelper.DensityPoint> dense = GhostDensityHelper.densify(
                source, radiusResolver, overlapFactor, minStep, maxStep, maxSubdivisions);

        float[] result = new float[dense.size() * 4];
        for (int i = 0; i < dense.size(); i++) {
            GhostDensityHelper.DensityPoint dp = dense.get(i);
            int idx = i * 4;
            result[idx] = (float) dp.x();
            result[idx + 1] = (float) dp.y();
            result[idx + 2] = (float) dp.z();
            result[idx + 3] = dp.progress();
        }

        int slot = cacheIndex % MAX_CACHED;
        cachedPoints[slot] = result;
        cachedTime[slot] = now;
        cachedHash[slot] = hashKey;
        cacheIndex++;

        return result;
    }

    // Очистка
    public static void clear() {
        for (int i = 0; i < MAX_CACHED; i++) {
            cachedPoints[i] = null;
            cachedHash[i] = 0;
        }
    }
}