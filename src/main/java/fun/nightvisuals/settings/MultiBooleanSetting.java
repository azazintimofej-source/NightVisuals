package fun.nightvisuals.settings;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MultiBooleanSetting extends Setting<List<String>> {

    private final List<String> modes;
    private boolean opened = false;

    public MultiBooleanSetting(String name, String... modes) {
        super(name, new ArrayList<>(), SettingType.MODE);
        this.modes = Arrays.asList(modes);
    }

    public List<String> getOptions() {
        return modes;
    }

    public int getSelectedCount() {
        return getValue().size();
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

    public boolean get(String mode) {
        return getValue().contains(mode);
    }

    public void toggle(String mode) {
        if (getValue().contains(mode)) {
            getValue().remove(mode);
        } else {
            getValue().add(mode);
        }
    }

    @Override
    public String[] getModes() {
        return modes.toArray(new String[0]);
    }

    @Override
    public void resetToDefault() {
        setValue(new ArrayList<>(getDefaultValue()));
    }
}