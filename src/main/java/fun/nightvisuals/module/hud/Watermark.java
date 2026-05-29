package fun.nightvisuals.module.hud;

import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.settings.BooleanSetting;
import fun.nightvisuals.settings.ColorSetting;
import fun.nightvisuals.settings.ModeSetting;
import fun.nightvisuals.settings.MultiBooleanSetting;
import fun.nightvisuals.settings.SizeSetting;

import java.awt.Color;
import java.util.Arrays;

@ModuleRegister(name = "Watermark", description = "Отображает информацию о клиенте", category = Module.Category.HUD)
public class Watermark extends Module {

    public static final ModeSetting mode = new ModeSetting("Режим", "Ватермарка 2", "Ватермарка 1", "Ватермарка 2");
    public static final MultiBooleanSetting elements = new MultiBooleanSetting("Элементы", "UID", "FPS", "PING", "TPS");
    public static final SizeSetting size = new SizeSetting("Размер", 3, 1, 10, 0.5f, 2.0f);
    public static final ModeSetting moonSide = new ModeSetting("Сторона луны", "Слева", "Слева", "Справа");
    public static final BooleanSetting useClientColor = new BooleanSetting("Использовать цвет клиента", true);
    public static final BooleanSetting useGradient = new BooleanSetting("Градиент", false);
    public static final BooleanSetting animatedGradient = new BooleanSetting("Анимация", true);
    public static final BooleanSetting animatedDetails = new BooleanSetting("Аним. детали", true);
    public static final ColorSetting singleColor = new ColorSetting("Цвет", new Color(0, 150, 255).getRGB());
    public static final ColorSetting color1 = new ColorSetting("Цвет 1", new Color(0, 200, 255).getRGB());
    public static final ColorSetting color2 = new ColorSetting("Цвет 2", new Color(150, 0, 255).getRGB());
    public static final ColorSetting textColor1 = new ColorSetting("Цвет текста 1", new Color(168, 85, 247).getRGB());
    public static final ColorSetting textColor2 = new ColorSetting("Цвет текста 2", new Color(192, 132, 252).getRGB());

    public static final BooleanSetting useLineColors = new BooleanSetting("\u0421\u0432\u043E\u0438 \u043B\u0438\u043D\u0438\u0438", false);
    public static final ColorSetting lineColor1 = new ColorSetting("\u041B\u0438\u043D\u0438\u0438 1", new Color(120, 205, 255).getRGB());
    public static final ColorSetting lineColor2 = new ColorSetting("\u041B\u0438\u043D\u0438\u0438 2", new Color(190, 130, 255).getRGB());

    public Watermark() {
        useClientColor.setVisible(() -> mode.getMode().equals("Ватермарка 1") || mode.getMode().equals("Ватермарка 2"));
        color1.setVisible(() -> useGradient.get() && !useClientColor.get());
        color2.setVisible(() -> useGradient.get() && !useClientColor.get());
        textColor1.setVisible(useGradient::get);
        textColor2.setVisible(useGradient::get);
        singleColor.setVisible(() -> !useGradient.get() && !useClientColor.get());
        animatedGradient.setVisible(() -> useGradient.get() || useClientColor.get());
        animatedDetails.setVisible(() -> mode.getMode().equals("Ватермарка 1") || mode.getMode().equals("Ватермарка 2"));
        elements.setVisible(() -> mode.getMode().equals("Ватермарка 1") || mode.getMode().equals("Ватермарка 2"));
        moonSide.setVisible(() -> mode.getMode().equals("Ватермарка 2"));
        elements.getValue().addAll(Arrays.asList("FPS", "PING", "TPS"));
        addSettings(mode, elements, size, moonSide, useClientColor, useGradient, animatedGradient, animatedDetails, textColor1, textColor2, singleColor, color1, color2);
    }
}
