package fun.nightvisuals.module.utilities;

import fun.nightvisuals.event.Event;
import fun.nightvisuals.event.impl.EventItemDrag;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.servers.ServerManager;
import fun.nightvisuals.utils.IMixinHandledScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;

@ModuleRegister(name = "ItemScroller", description = "Быстрый перенос предметов", category = Module.Category.UTILITIES)
public class ItemScroller extends Module {

    private long lastClickTime = 0;

    @Override
    public void onEvent(Event event) {
        if (!ConfigFetcher.getBool("itemScroller")) return;
        if (event instanceof EventItemDrag drag) {
            if (ServerManager.shouldHide(this)) return;
            if (!Screen.hasShiftDown()) return;
            if (!(mc.currentScreen instanceof HandledScreen<?> screen)) return;
            if (mc.interactionManager == null || mc.player == null) return;

            Slot slot = ((IMixinHandledScreen) screen).getHoveredSlot();
            if (slot == null || !slot.hasStack()) return;

            long now = System.currentTimeMillis();
            if (now - lastClickTime < 50) return;
            lastClickTime = now;

            ((IMixinHandledScreen) screen).handleSlotClick(slot, slot.id, 0, SlotActionType.QUICK_MOVE);
            drag.cancel();
        }
    }
}