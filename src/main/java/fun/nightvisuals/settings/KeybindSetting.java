package fun.nightvisuals.settings;

public class KeybindSetting extends Setting<Integer> {
    public KeybindSetting(String name, int defaultKey) {
        super(name, defaultKey, SettingType.KEYBIND);
    }

    public int getKey() {
        return getValue();
    }

    public void setKey(int key) {
        setValue(key);
    }
}
