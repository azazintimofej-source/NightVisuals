package fun.nightvisuals.settings;

import java.util.Arrays;
import java.util.List;

public class ModeSetting extends Setting<String> {

    private final List<String> modes;
    private boolean opened = false;

    public ModeSetting(String name, String defaultMode, String... modes) {
        super(name, defaultMode, SettingType.MODE);
        this.modes = Arrays.asList(modes);
    }

    public boolean isOpened() {
        return opened;
    }

    public void toggleOpened() {
        if (opened) {
            close();
        } else {
            SettingManager.setActiveOpened(this);
            opened = true;
        }
    }

    public void close() {
        this.opened = false;
        SettingManager.clearActive(this);
    }

    @Override
    public void closeDropdown() {
        this.opened = false;
    }

    public boolean is(String mode) {
        return getValue().equalsIgnoreCase(mode);
    }

    public String getMode() {
        return getValue();
    }

    public void setMode(String mode) {
        setValue(mode);
    }

    @Override
    public String[] getModes() {
        return modes.toArray(new String[0]);
    }

    @Override
    public void cycle() {
        int index = modes.indexOf(getValue());
        if (index != -1) {
            index = (index + 1) % modes.size();
            setValue(modes.get(index));
        }
    }
}