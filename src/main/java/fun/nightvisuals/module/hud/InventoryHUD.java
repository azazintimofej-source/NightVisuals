package fun.nightvisuals.module.hud;

import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.settings.BooleanSetting;
import fun.nightvisuals.settings.ColorSetting;
import fun.nightvisuals.settings.SizeSetting;

@ModuleRegister(name = "InventoryHUD", description = "Отображает вещи из инвентаря на экране", category = Module.Category.HUD)
public class InventoryHUD extends Module {
    public static final SizeSetting size = new SizeSetting("Размер", 2, 1, 10, 0.5f, 2.0f);
    public static final BooleanSetting slotBackground = new BooleanSetting("Фон слотов", true);
    public static final BooleanSetting background = new BooleanSetting("Фон", true);
    public static final BooleanSetting useClientColor = new BooleanSetting("Использовать цвет клиента", true);
    public static final ColorSetting color = new ColorSetting("Цвет", 0xFF9055FF);

    public InventoryHUD() {
        color.setVisible(() -> !useClientColor.get());
        addSettings(size, slotBackground, background, useClientColor, color);
    }
}
