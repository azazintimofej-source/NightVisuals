package fun.nightvisuals.event.impl;

import fun.nightvisuals.event.Event;
import net.minecraft.screen.slot.Slot;

public class EventItemDrag extends Event {
    private final Slot slot;

    public EventItemDrag(Slot slot) {
        this.slot = slot;
    }

    // Слот
    public Slot getSlot() {
        return slot;
    }
}