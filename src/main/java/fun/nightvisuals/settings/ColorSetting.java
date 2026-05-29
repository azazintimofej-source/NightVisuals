package fun.nightvisuals.settings;

import java.awt.Color;

public class ColorSetting extends Setting<Integer> {
    public ColorSetting(String name, int defaultColor) {
        super(name, defaultColor, SettingType.COLOR);
    }

    public Color getJavaColor() {
        return new Color(getValue(), true);
    }

    public int getColor() {
        return getValue();
    }

    public void setColor(int color) {
        this.setValue(color);
    }
}