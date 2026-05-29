package fun.nightvisuals.settings;

public class BooleanSetting extends Setting<Boolean> {
    public BooleanSetting(String name, boolean defaultValue) {
        super(name, defaultValue, SettingType.BOOLEAN);
    }

    public boolean get() { return getValue(); }

    public void set(boolean value) { setValue(value); }
}
