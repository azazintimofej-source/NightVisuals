package fun.nightvisuals.module.utilities;

import fun.nightvisuals.event.Event;
import fun.nightvisuals.event.impl.EventTick;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.servers.ServerManager;

@ModuleRegister(name = "AutoSprint", description = "Автоматический бег", category = Module.Category.UTILITIES)
public class AutoSprint extends Module {

    @Override
    public void onEvent(Event event) {
        if (!ConfigFetcher.getBool("autoSprint")) return;
        if (event instanceof EventTick) {
            if (mc.player == null) return;

            if (ServerManager.shouldHide(this)) return;

            boolean isMovingForward = mc.player.input.movementForward > 0;
            boolean canSprint = !mc.player.isSneaking() && !mc.player.isUsingItem() && !mc.player.horizontalCollision;
            boolean hasHunger = mc.player.getHungerManager().getFoodLevel() > 6;

            if (isMovingForward && canSprint && hasHunger) {
                mc.player.setSprinting(true);
            }
        }
    }
}