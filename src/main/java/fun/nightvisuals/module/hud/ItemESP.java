package fun.nightvisuals.module.hud;

import fun.nightvisuals.event.Event;
import fun.nightvisuals.event.impl.EventRenderWorld;
import fun.nightvisuals.hud.impl.ItemESPElement;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.settings.BooleanSetting;
import fun.nightvisuals.settings.ColorSetting;
import fun.nightvisuals.settings.NumberSetting;

import java.awt.Color;

@ModuleRegister(name = "ItemESP", description = "Показывает название предметов на земле", category = Module.Category.HUD)
public class ItemESP extends Module {

    public static final NumberSetting maxDistance = new NumberSetting("Дистанция", 5f, 1f, 5f, 1f);
    public static final NumberSetting bgAlpha = new NumberSetting("Прозрачность фона", 0.60f, 0.0f, 1.0f, 0.05f);
    public static final BooleanSetting useClientColor = new BooleanSetting("Использовать цвет клиента", true);
    public static final ColorSetting color = new ColorSetting("Цвет", new Color(90, 90, 90).getRGB());
    public static final BooleanSetting showCount = new BooleanSetting("Кол-во предметов", true);

    public ItemESP() {
        color.setVisible(() -> !useClientColor.get());
        addSettings(maxDistance, bgAlpha, useClientColor, color, showCount);
    }

    @Override
    public void onEvent(Event event) {
        if (event instanceof EventRenderWorld renderWorld) {
            ItemESPElement.renderWorld(renderWorld);
        }
    }
}
