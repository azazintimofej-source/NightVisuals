package fun.nightvisuals.event.impl;

import fun.nightvisuals.event.Event;
import net.minecraft.entity.ItemEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public class EventCollision extends Event {
    private final ItemEntity entity;
    private final BlockPos pos;
    private final Vec3d velocity;

    public EventCollision(ItemEntity entity, BlockPos pos, Vec3d velocity) {
        this.entity = entity;
        this.pos = pos;
        this.velocity = velocity;
    }

    // Сущность
    public ItemEntity getEntity() { return entity; }
    // Позиция
    public BlockPos getPos() { return pos; }
    // Скорость
    public Vec3d getVelocity() { return velocity; }
}