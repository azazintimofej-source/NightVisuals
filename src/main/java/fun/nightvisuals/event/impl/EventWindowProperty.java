package fun.nightvisuals.event.impl;

import fun.nightvisuals.event.Event;

@SuppressWarnings("unused")
public class EventWindowProperty extends Event {
    private final int windowId;
    private final int property;
    private final int value;

    public EventWindowProperty(int windowId, int property, int value) {
        this.windowId = windowId;
        this.property = property;
        this.value = value;
    }

    // Окно
    public int getWindowId() { return windowId; }
    // Свойство
    public int getProperty() { return property; }
    // Значение
    public int getValue() { return value; }
}