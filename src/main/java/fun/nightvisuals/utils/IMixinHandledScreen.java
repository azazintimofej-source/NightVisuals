package fun.nightvisuals.utils;

import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;

public interface IMixinHandledScreen {
    Slot getHoveredSlot();
    void handleSlotClick(Slot slot, int slotId, int button, SlotActionType actionType);
}