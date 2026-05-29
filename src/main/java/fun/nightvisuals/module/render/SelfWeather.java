package fun.nightvisuals.module.render;

import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.settings.ModeSetting;
import fun.nightvisuals.settings.NumberSetting;

@ModuleRegister(name = "SelfWeather", description = "Меняет погоду локально", category = Module.Category.RENDER)
public class SelfWeather extends Module {

    public static ModeSetting weatherMode = new ModeSetting("Режим", "Ясно", "Ясно", "Дождь", "Гроза", "Кастом");
    public static NumberSetting customRain = new NumberSetting("Сила дождя", 0.5f, 0.0f, 1.0f, 0.01f);
    public static NumberSetting customThunder = new NumberSetting("Сила грозы", 0.0f, 0.0f, 1.0f, 0.01f);

    public SelfWeather() {
        customRain.setVisible(() -> weatherMode.is("Кастом"));
        customThunder.setVisible(() -> weatherMode.is("Кастом"));
        addSettings(weatherMode, customRain, customThunder);
    }
}