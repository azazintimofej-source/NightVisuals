package fun.nightvisuals.cache;

import java.util.HashMap;
import java.util.Map;

public class HealthCache {

    private static final Map<Integer, Float> healthCache = new HashMap<>();
    private static final Map<Integer, Float> maxHealthCache = new HashMap<>();
    private static final Map<Integer, Long> timestamps = new HashMap<>();

    private static final long EXPIRE_MS = 15000;

    // Обновление
    public static void update(int entityId, float hp) {
        healthCache.put(entityId, hp);
        timestamps.put(entityId, System.currentTimeMillis());
    }

    // Обновление
    public static void updateMaxHealth(int entityId, float maxHp) {
        if (maxHp > 0) {
            maxHealthCache.put(entityId, maxHp);
            timestamps.put(entityId, System.currentTimeMillis());
        }
    }

    // Получение
    public static float get(int entityId, float fallback) {
        Long time = timestamps.get(entityId);

        if (time == null || System.currentTimeMillis() - time > EXPIRE_MS) {
            return fallback;
        }

        return healthCache.getOrDefault(entityId, fallback);
    }

    // Получение
    public static float getMaxHealth(int entityId, float fallback) {
        Long time = timestamps.get(entityId);
        if (time == null || System.currentTimeMillis() - time > EXPIRE_MS) {
            maxHealthCache.remove(entityId);
            return fallback;
        }
        Float cached = maxHealthCache.get(entityId);
        return (cached != null && cached > 0) ? cached : fallback;
    }

    // Удаление
    public static void remove(int entityId) {
        healthCache.remove(entityId);
        maxHealthCache.remove(entityId);
        timestamps.remove(entityId);
    }

    // Очистка
    public static void clear() {
        healthCache.clear();
        maxHealthCache.clear();
        timestamps.clear();
    }
}
