package fun.nightvisuals.render.core;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import java.util.UUID;

public class MixinRenderContext {
    private static final ThreadLocal<LivingEntity> currentEntity = new ThreadLocal<>();
    private static final ThreadLocal<Entity> currentAnyEntity = new ThreadLocal<>();

    public static void setEntity(LivingEntity entity) {
        currentEntity.set(entity);
    }

    public static LivingEntity getEntity() {
        return currentEntity.get();
    }

    public static void setAnyEntity(Entity entity) {
        currentAnyEntity.set(entity);
    }

    public static Entity getAnyEntity() {
        return currentAnyEntity.get();
    }

    public static UUID getUUID() {
        LivingEntity e = currentEntity.get();
        return e != null ? e.getUuid() : null;
    }

    public static int getEntityId() {
        LivingEntity e = currentEntity.get();
        return e != null ? e.getId() : -1;
    }

    public static void clear() {
        currentEntity.remove();
    }

    public static void clearAny() {
        currentAnyEntity.remove();
    }
}