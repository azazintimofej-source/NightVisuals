package fun.nightvisuals.trackers;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class AttackTracker {
    private static final Map<Integer, Long> recentAttacks = new ConcurrentHashMap<>();
    private static final Map<Integer, double[]> attackPositions = new ConcurrentHashMap<>();

    public static void markAttacked(int entityId, double x, double y, double z, double height) {
        recentAttacks.put(entityId, System.currentTimeMillis());
        attackPositions.put(entityId, new double[]{x, y, z, height});
    }

    public static boolean wasRecentlyAttacked(int entityId) {
        Long time = recentAttacks.get(entityId);
        if (time == null) return false;
        if (System.currentTimeMillis() - time > 500) {
            recentAttacks.remove(entityId);
            attackPositions.remove(entityId);
            return false;
        }
        return true;
    }

    public static double[] getLastPosition(int entityId) {
        return attackPositions.get(entityId);
    }

    public static void cleanup() {
        long now = System.currentTimeMillis();
        recentAttacks.entrySet().removeIf(e -> now - e.getValue() > 2000);
        attackPositions.entrySet().removeIf(e -> !recentAttacks.containsKey(e.getKey()));
    }
}