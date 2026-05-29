package fun.nightvisuals.module.visuals;

import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.settings.ColorSetting;
import fun.nightvisuals.settings.ModeSetting;
import fun.nightvisuals.settings.NumberSetting;

import java.awt.Color;

@ModuleRegister(name = "GuiParticles", description = "Отрисовывает частицы в меню", category = Module.Category.VISUALS)
public class GuiParticles extends Module {
    public static ModeSetting mode = new ModeSetting("Тип", "Круги", "Круги", "Линии", "Снег", "Листья");
    public static NumberSetting amount = new NumberSetting("Количество", 250, 50, 250, 1.0f);
    public static ColorSetting leavesColor = new ColorSetting("Цвет листьев", new Color(196, 118, 43, 220).getRGB());

    public GuiParticles() {
        leavesColor.setVisible(() -> mode.getMode().equals("Листья"));
        this.addSettings(mode, amount, leavesColor);
    }
}
