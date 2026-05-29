package fun.nightvisuals.cache;

import net.minecraft.entity.LivingEntity;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class HitTargetCache {

    private HitTargetCache() {}

    private static final ConcurrentHashMap<Integer, HitTarget> targets = new ConcurrentHashMap<>();
    private static final long EXPIRE_MS = 10_000L;
    private static final long KILL_CREDIT_WINDOW_MS = 2_500L;

    // Регистрация
    public static void register(LivingEntity entity) {
        if (entity == null) return;
        targets.put(entity.getId(), new HitTarget(
                entity, entity.getX(), entity.getY(), entity.getZ(),
                entity.getHeight(), entity.getHealth(), System.currentTimeMillis()
        ));
    }

    // Проверка
    public static boolean contains(int entityId) {
        return targets.containsKey(entityId);
    }

    public interface KillCallback {
        void onKill(LivingEntity entity, double x, double y, double z, float entityHeight);
    }

    // Обработка
    public static void tick(KillCallback callback) {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<Integer, HitTarget>> it = targets.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, HitTarget> entry = it.next();
            HitTarget ht = entry.getValue();
            try {
                if (ht.entity != null && !ht.entity.isDead() && !ht.entity.isRemoved() && ht.entity.getHealth() > 0) {
                    ht.lastX = ht.entity.getX();
                    ht.lastY = ht.entity.getY();
                    ht.lastZ = ht.entity.getZ();
                    ht.entityHeight = ht.entity.getHeight();
                    ht.lastHealth = ht.entity.getHealth();
                }

                boolean killed = false;
                if (ht.entity != null) {
                    killed = ht.entity.isDead() || ht.entity.getHealth() <= 0;
                } else if (ht.lastHealth <= 0f) {
                    killed = true;
                }

                if (killed) {
                    if (now - ht.hitTime <= KILL_CREDIT_WINDOW_MS) {
                        callback.onKill(ht.entity, ht.lastX, ht.lastY, ht.lastZ, ht.entityHeight);
                    }
                    it.remove();
                    continue;
                }

                if (ht.entity == null || ht.entity.isRemoved()) {
                    it.remove();
                    continue;
                }

                if (now - ht.hitTime > EXPIRE_MS) {
                    it.remove();
                }
            } catch (Exception e) {
                it.remove();
            }
        }
    }

    // Очистка
    public static void clear() {
        targets.clear();
    }

    private static class HitTarget {
        final LivingEntity entity;
        double lastX, lastY, lastZ;
        float entityHeight;
        float lastHealth;
        final long hitTime;

        HitTarget(LivingEntity e, double x, double y, double z, float h, float health, long t) {
            entity = e; lastX = x; lastY = y; lastZ = z; entityHeight = h; lastHealth = health; hitTime = t;
        }
    }
}
