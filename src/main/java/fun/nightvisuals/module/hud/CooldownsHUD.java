package fun.nightvisuals.module.hud;

import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.settings.BooleanSetting;
import fun.nightvisuals.settings.ColorSetting;
import fun.nightvisuals.settings.SizeSetting;

@ModuleRegister(name = "CooldownsHUD", description = "Отображает активные кулдауны в HUD", category = Module.Category.HUD)
public class CooldownsHUD extends Module {

    public static final SizeSetting size = new SizeSetting("Размер", 3, 1, 10, 0.5f, 2.0f);
    public static final BooleanSetting useClientColor = new BooleanSetting("Использовать цвет клиента", true);
    public static final ColorSetting color = new ColorSetting("Цвет", 0xFF9055FF);

    public CooldownsHUD() {
        color.setVisible(() -> !useClientColor.get());
        addSettings(size, useClientColor, color);
    }
}
