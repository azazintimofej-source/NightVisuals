package fun.nightvisuals.render.effects.killeffects;

import java.awt.Color;
import java.util.concurrent.ConcurrentHashMap;

public final class KillEffectState {

    private static final java.util.Set<Integer> completedDissolves = java.util.Collections.synchronizedSet(new java.util.HashSet<>());

    private KillEffectState() {}

    public static final ConcurrentHashMap<Integer, Long> processedKills = new ConcurrentHashMap<>();

    public static final ConcurrentHashMap<Integer, DissolveState> dissolveStates = new ConcurrentHashMap<>();

    public static final ConcurrentHashMap<Integer, double[]> deathPositions = new ConcurrentHashMap<>();

    private static long lastCleanup = 0L;
    private static final long CLEANUP_INTERVAL_MS = 5000L;
    private static final long PROCESSED_TTL_MS    = 8000L;

    public static void tick() {
        long now = System.currentTimeMillis();
        if (now - lastCleanup < CLEANUP_INTERVAL_MS) return;
        lastCleanup = now;

        processedKills.entrySet().removeIf(e -> now - e.getValue() > PROCESSED_TTL_MS);

        dissolveStates.entrySet().removeIf(e -> {
            if (e.getValue().isExpired()) {
                int entityId = e.getKey();
                deathPositions.remove(entityId);
                if (!completedDissolves.contains(entityId)) {
                    markDissolveCompleted(entityId);
                }
                return true;
            }
            return false;
        });
    }

    public static double[] getDeathPosition(int entityId) {
        return deathPositions.get(entityId);
    }

    public static void removeDeathPosition(int entityId) {
        deathPositions.remove(entityId);
    }

    public static DissolveState getDissolveState(int entityId) {
        DissolveState s = dissolveStates.get(entityId);
        if (s != null && s.isExpired()) {
            dissolveStates.remove(entityId);
            deathPositions.remove(entityId);
            return null;
        }
        return s;
    }

    public static boolean wasProcessed(int entityId) {
        Long time = processedKills.get(entityId);
        if (time == null) return false;
        if (System.currentTimeMillis() - time > PROCESSED_TTL_MS) {
            processedKills.remove(entityId);
            return false;
        }
        return true;
    }

    public static final class DissolveState {

        private final long   startTime;
        private final long   durationMs;
        private final float[] colorRGB;
        private final String dissolveMode;

        public DissolveState(long startTime, long durationMs, Color color, String dissolveMode) {
            this.startTime   = startTime;
            this.durationMs  = durationMs;
            this.colorRGB    = new float[]{
                    color.getRed()   / 255f,
                    color.getGreen() / 255f,
                    color.getBlue()  / 255f
            };
            this.dissolveMode = dissolveMode;
        }

        public float getProgress() {
            return Math.min(1f, Math.max(0f,
                    (float)(System.currentTimeMillis() - startTime) / (float)durationMs));
        }

        public boolean isExpired() {
            return System.currentTimeMillis() - startTime > durationMs + 2500L;
        }

        public long    getDurationMs()  { return durationMs;  }
        public float[] getColorRGB()    { return colorRGB;    }
        public String  getDissolveMode(){ return dissolveMode; }
    }

    public static boolean isDissolveCompleted(int entityId) {
        return completedDissolves.contains(entityId);
    }

    public static void markDissolveCompleted(int entityId) {
        completedDissolves.add(entityId);
    }

    public static void removeDissolveCompleted(int entityId) {
        completedDissolves.remove(entityId);
    }

    public static void clearIfAlive(int entityId) {
        dissolveStates.remove(entityId);
        completedDissolves.remove(entityId);
        processedKills.remove(entityId);
        deathPositions.remove(entityId);
    }

    public static boolean hasAnyState(int entityId) {
        return dissolveStates.containsKey(entityId)
                || completedDissolves.contains(entityId)
                || processedKills.containsKey(entityId);
    }
}