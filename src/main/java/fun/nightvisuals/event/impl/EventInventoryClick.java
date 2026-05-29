package fun.nightvisuals.event.impl;

import fun.nightvisuals.event.Event;
import net.minecraft.screen.slot.SlotActionType;

@SuppressWarnings("unused")
public class EventInventoryClick extends Event {
    private final int slotId;
    private final int button;
    private final SlotActionType actionType;

    public EventInventoryClick(int slotId, int button, SlotActionType actionType) {
        this.slotId = slotId;
        this.button = button;
        this.actionType = actionType;
    }

    // Слот
    public int getSlotId() { return slotId; }
    // Кнопка
    public int getButton() { return button; }
    // Действие
    public SlotActionType getActionType() { return actionType; }
}