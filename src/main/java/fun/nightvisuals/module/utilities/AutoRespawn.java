package fun.nightvisuals.module.utilities;

import fun.nightvisuals.event.Event;
import fun.nightvisuals.event.impl.EventTick;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.settings.BooleanSetting;
import fun.nightvisuals.settings.NumberSetting;
import net.minecraft.client.gui.screen.DeathScreen;

@ModuleRegister(name = "AutoRespawn", description = "Автоматически возрождает при смерти", category = Module.Category.UTILITIES)
public class AutoRespawn extends Module {

    public static BooleanSetting withDelay = new BooleanSetting("С задержкой", false);
    public static NumberSetting delaySec = new NumberSetting("Задержка (сек)", 2.0f, 0.5f, 10.0f, 0.5f);

    private long deathTime = -1;

    public AutoRespawn() {
        delaySec.setVisible(withDelay::get);
        addSettings(withDelay, delaySec);
    }

    @Override
    public void onEvent(Event event) {
        if (!ConfigFetcher.getBool("autoRespawn")) return;
        if (event instanceof EventTick) {
            if (mc.player == null) return;

            if (mc.currentScreen instanceof DeathScreen) {
                if (withDelay.get()) {
                    if (deathTime == -1) {
                        deathTime = System.currentTimeMillis();
                    }
                    long elapsed = System.currentTimeMillis() - deathTime;
                    if (elapsed >= (long) (delaySec.getFloat() * 1000f)) {
                        respawn();
                    }
                } else {
                    respawn();
                }
            } else {
                deathTime = -1;
            }
        }
    }

    private void respawn() {
        mc.player.requestRespawn();
        mc.setScreen(null);
        deathTime = -1;
    }
}