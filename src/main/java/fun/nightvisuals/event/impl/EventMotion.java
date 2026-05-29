package fun.nightvisuals.event.impl;

import fun.nightvisuals.event.Event;

@SuppressWarnings("unused")
public class EventMotion extends Event {
    private float yaw;
    private float pitch;
    private boolean onGround;

    public EventMotion(float yaw, float pitch, boolean onGround) {
        this.yaw = yaw;
        this.pitch = pitch;
        this.onGround = onGround;
    }

    // Получение
    public float getYaw() { return yaw; }
    // Установка
    public void setYaw(float yaw) { this.yaw = yaw; }

    // Получение
    public float getPitch() { return pitch; }
    // Установка
    public void setPitch(float pitch) { this.pitch = pitch; }

    // Получение
    public boolean isOnGround() { return onGround; }
    // Установка
    public void setOnGround(boolean onGround) { this.onGround = onGround; }
}