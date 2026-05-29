package fun.nightvisuals.module.render;

import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.settings.BooleanSetting;

@ModuleRegister(name = "NoRender", description = "Убирает лишние визуальные эффекты", category = Module.Category.RENDER)
public class NoRender extends Module {

    // Вся логика в миксинах.

    public static BooleanSetting fire = new BooleanSetting("Без огня", true);
    public static BooleanSetting fog = new BooleanSetting("Без тумана", true);
    public static BooleanSetting disableCustomFog = new BooleanSetting("Без кастомного тумана", false);
    public static BooleanSetting hurtCam = new BooleanSetting("Без тряски камеры", true);
    public static BooleanSetting noSprintView = new BooleanSetting("Без тряски спринта", false);
    public static BooleanSetting totem = new BooleanSetting("Без эффекта тотема", true);
    public static BooleanSetting portal = new BooleanSetting("Без эффекта портала", true);
    public static BooleanSetting bossbar = new BooleanSetting("Без боссбара", false);
    public static BooleanSetting scoreboard = new BooleanSetting("Без скорборда", false);

    public NoRender() {
        disableCustomFog.setVisible(() -> fog.get());
        addSettings(fire, fog, disableCustomFog, hurtCam, noSprintView, totem, portal, bossbar, scoreboard);
    }
}