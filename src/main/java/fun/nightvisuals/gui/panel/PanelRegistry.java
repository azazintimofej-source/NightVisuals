package fun.nightvisuals.gui.panel;

import fun.nightvisuals.gui.CsGUI;
import fun.nightvisuals.binds.BindPanel;
import fun.nightvisuals.config.ConfigPanel;
import fun.nightvisuals.friend.FriendPanel;

import java.util.EnumMap;
import java.util.Map;

public class PanelRegistry {

    private static final Map<CsGUI.ActiveView, SubPanel> panels = new EnumMap<>(CsGUI.ActiveView.class);

    public static void init() {
        panels.put(CsGUI.ActiveView.CONFIG, new ConfigPanel());
        panels.put(CsGUI.ActiveView.FRIENDS, (SubPanel) new FriendPanel());
        panels.put(CsGUI.ActiveView.BINDS, (SubPanel) new BindPanel());
    }

    public static SubPanel getPanel(CsGUI.ActiveView view) {
        return panels.get(view);
    }
}