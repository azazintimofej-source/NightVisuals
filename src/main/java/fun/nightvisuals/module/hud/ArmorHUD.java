package fun.nightvisuals.module.hud;

import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.settings.ColorSetting;
import fun.nightvisuals.settings.SizeSetting;

import java.awt.Color;

@ModuleRegister(name = "ArmorHUD", description = "Показывает броню и её прочность", category = Module.Category.HUD)
public class ArmorHUD extends Module {

    public static final SizeSetting size = new SizeSetting("Размер", 3, 1, 10, 0.5f, 2.0f);
    public static final ColorSetting textColor = new ColorSetting("Цвет текста", Color.WHITE.getRGB());

    public ArmorHUD() {
        addSettings(size, textColor);
    }
}
