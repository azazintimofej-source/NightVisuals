package fun.nightvisuals.event.impl;

import fun.nightvisuals.event.Event;

public class EventKey extends Event {
    private final int key;

    public EventKey(int key) {
        this.key = key;
    }

    // Клавиша
    public int getKey() {
        return key;
    }
}