package fun.nightvisuals.event.impl;

import fun.nightvisuals.event.Event;

public class EventMouseRelease extends Event {
    private final int button;

    public EventMouseRelease(int button) {
        this.button = button;
    }

    // Кнопка
    public int getButton() {
        return button;
    }
}