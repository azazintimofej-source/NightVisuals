package fun.nightvisuals.settings;

public class StringSetting extends Setting<String> {

    public StringSetting(String name, String defaultValue) {
        super(name, defaultValue, SettingType.STRING);
    }

    public String get() {
        return getValue();
    }

    public void set(String value) {
        setValue(value);
    }
}
