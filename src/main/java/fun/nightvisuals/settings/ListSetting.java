package fun.nightvisuals.settings;

import java.util.ArrayList;
import java.util.List;

public class ListSetting extends Setting<List<String>> {

    public ListSetting(String name) {
        super(name, new ArrayList<>(), SettingType.STRING);
    }

    public List<String> get() {
        return getValue();
    }

    public void add(String value) {
        String trimmed = value.trim();
        if (!trimmed.isEmpty() && !getValue().contains(trimmed)) {
            getValue().add(trimmed);
        }
    }

    public void remove(String value) {
        getValue().remove(value);
    }
}