package fun.nightvisuals.event.impl;

import fun.nightvisuals.event.Event;
import net.minecraft.entity.LivingEntity;

public class EventKillEntity extends Event {
    private final LivingEntity entity;
    private final double x, y, z;
    private final float entityHeight;

    public EventKillEntity(LivingEntity entity, double x, double y, double z, float entityHeight) {
        this.entity = entity;
        this.x = x;
        this.y = y;
        this.z = z;
        this.entityHeight = entityHeight;
    }

    // Сущность
    public LivingEntity getEntity() { return entity; }
    // X
    public double getX() { return x; }
    // Y
    public double getY() { return y; }
    // Z
    public double getZ() { return z; }
    // Высота
    public float getEntityHeight() { return entityHeight; }
}