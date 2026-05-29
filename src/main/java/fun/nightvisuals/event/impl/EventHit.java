package fun.nightvisuals.event.impl;

import fun.nightvisuals.event.Event;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

@SuppressWarnings("unused")
public class EventHit extends Event {

    private final LivingEntity target;
    private final int entityId;
    private final double x;
    private final double y;
    private final double z;
    private final double height;
    private final boolean crit;

    public EventHit(LivingEntity target, boolean crit) {
        this.target = target;
        this.entityId = target.getId();
        this.x = target.getX();
        this.y = target.getY();
        this.z = target.getZ();
        this.height = target.getHeight();
        this.crit = crit;
    }

    public EventHit(int entityId, double x, double y, double z, double height, boolean crit) {
        this.target = null;
        this.entityId = entityId;
        this.x = x;
        this.y = y;
        this.z = z;
        this.height = height;
        this.crit = crit;
    }

    public LivingEntity getLivingTarget() {
        return target;
    }

    public Entity getTarget() {
        return target;
    }

    public int getEntityId() {
        return entityId;
    }

    public boolean isCrit() {
        return crit;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getZ() {
        return z;
    }

    public double getHeight() {
        return height;
    }
}