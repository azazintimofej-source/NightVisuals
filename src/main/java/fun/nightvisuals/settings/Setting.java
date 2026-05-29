package fun.nightvisuals.settings;

import java.util.function.Supplier;

public class Setting<T> {
    String name;
    private String description;
    private T value;
    private T defaultValue;
    private SettingType type;
    private T min;
    private T max;
    private String[] modes;
    private Supplier<Boolean> visibility = () -> true;

    public enum SettingType {
        BOOLEAN,
        SLIDER,
        SIZE,
        MODE,
        KEYBIND,
        COLOR,
        STRING
    }

    public void cycle() {}

    public Setting(String name, T defaultValue, SettingType type) {
        this.name = name;
        this.value = defaultValue;
        this.defaultValue = defaultValue;
        this.type = type;
    }

    public String getName() {
        return name;
    }

    public T getValue() {
        return value;
    }

    public T getDefaultValue() {
        return defaultValue;
    }

    public T getMin() {
        return min;
    }

    public T getMax() {
        return max;
    }

    public void closeDropdown() {}

    public boolean getBoolean() {
        return value instanceof Boolean ? (Boolean) value : false;
    }

    public float getFloat() {
        if (value instanceof Float) return (Float) value;
        if (value instanceof Number) return ((Number) value).floatValue();
        return 0.0f;
    }

    public Setting<T> setVisible(Supplier<Boolean> visibility) {
        this.visibility = visibility;
        return this;
    }

    public boolean isVisible() {
        return visibility.get();
    }

    public String getString() {
        return value != null ? value.toString() : "";
    }

    public void setModes(String[] modes) {
        this.modes = modes;
    }

    public String[] getModes() {
        return modes;
    }

    public void setValue(T value) {
        this.value = value;
    }

    public void resetToDefault() {
        this.value = defaultValue;
    }
}
