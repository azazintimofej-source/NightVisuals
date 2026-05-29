package fun.nightvisuals.event;

import net.minecraft.entity.Entity;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class LocalProjectileTracker {

    private static final long KEEP_MS = 15_000L;
    private static final Map<Integer, Long> LOCAL_PROJECTILES = new ConcurrentHashMap<>();

    private static final Map<Integer, Long> recentHitTargets = new ConcurrentHashMap<>();
    private static final long HIT_WINDOW_MS = 200L;

    private LocalProjectileTracker() {
    }

    public static void mark(Entity projectile) {
        if (projectile == null) return;
        cleanup();
        LOCAL_PROJECTILES.put(projectile.getId(), System.currentTimeMillis());
    }

    public static boolean isMarked(Entity projectile) {
        if (projectile == null) return false;

        Long time = LOCAL_PROJECTILES.get(projectile.getId());
        if (time == null) return false;
        if (System.currentTimeMillis() - time > KEEP_MS) {
            LOCAL_PROJECTILES.remove(projectile.getId());
            return false;
        }
        return true;
    }

    public static void unmark(Entity projectile) {
        if (projectile == null) return;
        LOCAL_PROJECTILES.remove(projectile.getId());
    }

    public static void markHitTarget(Entity target) {
        if (target == null) return;
        recentHitTargets.put(target.getId(), System.currentTimeMillis());
    }

    public static boolean wasRecentlyHitByLocal(Entity target) {
        if (target == null) return false;
        Long time = recentHitTargets.get(target.getId());
        if (time == null) return false;
        if (System.currentTimeMillis() - time > HIT_WINDOW_MS) {
            recentHitTargets.remove(target.getId());
            return false;
        }
        return true;
    }

    private static void cleanup() {
        long now = System.currentTimeMillis();
        LOCAL_PROJECTILES.entrySet().removeIf(entry -> now - entry.getValue() > KEEP_MS);
    }
}