package fun.nightvisuals.event.impl;

import fun.nightvisuals.event.Event;

public class EventFOVUpdate extends Event {
    private float fov;

    public EventFOVUpdate(float fov) {
        this.fov = fov;
    }

    // Получение
    public float getFov() {
        return fov;
    }
    // Установка
    public void setFov(float fov) {
        this.fov = fov;
    }
}