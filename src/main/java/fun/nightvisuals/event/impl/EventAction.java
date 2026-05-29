package fun.nightvisuals.event.impl;

import fun.nightvisuals.event.Event;

@SuppressWarnings("unused")
public class EventAction extends Event {
    private final Action action;

    public EventAction(Action action) {
        this.action = action;
    }

    public Action getAction() {
        return action;
    }

    public enum Action {
        OPEN_CONTAINER,
        CLOSE_CONTAINER,
        BREAK_BLOCK,
        USE_ITEM
    }
}