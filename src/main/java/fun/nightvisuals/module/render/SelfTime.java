package fun.nightvisuals.module.render;

import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.settings.ModeSetting;
import fun.nightvisuals.settings.NumberSetting;

@ModuleRegister(name = "SelfTime", description = "Визуально меняет время суток", category = Module.Category.RENDER)
public class SelfTime extends Module {

    public static ModeSetting mode = new ModeSetting("Режим", "День", "День", "Ночь", "Закат", "Утро", "Кастом");
    public static NumberSetting customTime = new NumberSetting("Кастом время", 12000, 0, 24000, 100);

    public SelfTime() {
        customTime.setVisible(() -> mode.is("Кастом"));
        addSettings(mode, customTime);
    }

    @Override
    public void onTick() {
        if (mc.world == null) return;
        if (!ConfigFetcher.getBool("selfTime")) return;

        long time;
        switch (mode.getMode()) {
            case "Ночь": time = 18000; break;
            case "Закат": time = 13000; break;
            case "Утро": time = 0; break;
            case "Кастом": time = customTime.getValue().longValue(); break;
            default: time = 6000; break;
        }

        mc.world.getLevelProperties().setTimeOfDay(time);
    }
}