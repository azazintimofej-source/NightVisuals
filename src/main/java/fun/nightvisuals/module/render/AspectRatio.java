package fun.nightvisuals.module.render;

import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.settings.ModeSetting;
import fun.nightvisuals.settings.NumberSetting;

@ModuleRegister(name = "AspectRatio", description = "Растяг экрана", category = Module.Category.RENDER)
public class AspectRatio extends Module {
    public static ModeSetting mode = new ModeSetting("Пресеты", "16:9", "16:9", "4:3", "21:9", "1:1", "Кастом");
    public static NumberSetting ratio = new NumberSetting("Значение", 1.2f, 0.1f, 4.0f, 0.1f);

    public AspectRatio() {
        ratio.setVisible(() -> mode.getMode().equals("Кастом"));

        this.addSettings(mode, ratio);
    }

    public static double getAspectRatio() {
        return switch (mode.getMode()) {
            case "4:3" -> 1.33333333333d;
            case "16:9" -> 1.77777777778d;
            case "21:9" -> 2.33333333333d;
            case "1:1" -> 1.0d;
            default -> ratio.getValue();
        };
    }
}