package fun.nightvisuals.settings;

public class SettingManager {

    private static Setting<?> activeOpenedSetting = null;

    public static Setting<?> getActiveOpened() {
        return activeOpenedSetting;
    }

    public static void setActiveOpened(Setting<?> setting) {
        if (activeOpenedSetting != null && activeOpenedSetting != setting) {
            activeOpenedSetting.closeDropdown();
        }
        activeOpenedSetting = setting;
    }

    public static void clearActive(Setting<?> setting) {
        if (activeOpenedSetting == setting) {
            activeOpenedSetting = null;
        }
    }
}