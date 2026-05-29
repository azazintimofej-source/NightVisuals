package fun.nightvisuals.gui;

import fun.nightvisuals.gui.components.SettingsPanel;
import fun.nightvisuals.module.Module;

public final class GuiStateSync {
    private GuiStateSync() {}

    public static void save(CsGUI.ActiveView activeView, Module.Category selectedCategory, SettingsPanel settingsPanel) {
        GuiStateManager.State state = new GuiStateManager.State();
        state.activeView = activeView.name();
        state.selectedCategory = selectedCategory.name();
        state.settingsPanelVisible = settingsPanel.isVisible();
        Module selectedModule = settingsPanel.getSelectedModule();
        state.settingsModuleName = selectedModule != null ? selectedModule.getName() : null;
        GuiStateManager.saveState(state);
    }
}
