package fun.nightvisuals.module.render;

import fun.nightvisuals.event.Event;
import fun.nightvisuals.event.impl.EventFOVUpdate;
import fun.nightvisuals.event.impl.EventTick;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.settings.KeybindSetting;
import fun.nightvisuals.settings.NumberSetting;
import org.lwjgl.glfw.GLFW;

@ModuleRegister(name = "Zoom", description = "Приближение камеры", category = Module.Category.RENDER)
public class Zoom extends Module {

    public final NumberSetting zoomFactor = new NumberSetting("Сила зума", 4.0f, 1.0f, 10.0f, 0.1f);
    public final KeybindSetting zoomKey = new KeybindSetting("Клавиша зума", GLFW.GLFW_KEY_C);
    private boolean isZooming = false;

    public Zoom() {
        addSettings(zoomFactor, zoomKey);
    }

    @Override
    public void onEvent(Event event) {
        if (!ConfigFetcher.getBool("zoom")) return;

        if (event instanceof EventTick) {
            isZooming = zoomKey.getKey() != -1
                    && GLFW.glfwGetKey(mc.getWindow().getHandle(), zoomKey.getKey()) == GLFW.GLFW_PRESS
                    && mc.currentScreen == null;
        }

        if (event instanceof EventFOVUpdate e) {
            if (isZooming) {
                e.setFov(e.getFov() / zoomFactor.getValue().floatValue());
            }
        }
    }

    @Override
    public void onDisable() {
        isZooming = false;
        super.onDisable();
    }
}
