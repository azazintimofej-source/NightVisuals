package fun.nightvisuals.event;

import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleManager;

public class EventBus {
    // Рассылка
    public static void post(Event event) {
        for (Module m : ModuleManager.modules) {
            if (m.isEnabled()) {
                m.onEvent(event);
            }
        }
    }
}