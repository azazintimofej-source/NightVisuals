package fun.nightvisuals.module.hud;

import fun.nightvisuals.event.Event;
import fun.nightvisuals.event.impl.EventHit;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.settings.*;
import net.minecraft.entity.Entity;

import java.awt.Color;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@ModuleRegister(name = "TargetHUD", description = "Красиво отображает цель", category = Module.Category.HUD)
public class TargetHUD extends Module {
    private static final long HIT_COLOR_DURATION = 420L;
    private static final Map<UUID, HitInfo> hitMap = new ConcurrentHashMap<>();

    public static final ModeSetting mode = new ModeSetting("Иконка", "2D", "3D", "2D");
    public static final BooleanSetting shake = new BooleanSetting("Тряска при ударе", true);
    public static final BooleanSetting useClientColor = new BooleanSetting("Использовать цвет клиента", true);
    public static final BooleanSetting customHealthBarColor = new BooleanSetting("Кастомный цвет полоски", false);
    public static final ColorSetting healthBarColor = new ColorSetting("Цвет полоски HP", new Color(144, 85, 255).getRGB());
    public static final BooleanSetting healthBarGradient = new BooleanSetting("Градиент полоски HP", false);
    public static final ColorSetting healthBarGradientStart = new ColorSetting("Цвет градиента 1", new Color(144, 85, 255).getRGB());
    public static final ColorSetting healthBarGradientEnd = new ColorSetting("Цвет градиента 2", new Color(255, 110, 210).getRGB());
    public static final BooleanSetting customHitHealthBarColor = new BooleanSetting("Кастомный цвет при ударе", false);
    public static final BooleanSetting onlyCritHitHealthBarColor = new BooleanSetting("Только при крите", false);
    public static final ColorSetting hitHealthBarColor = new ColorSetting("Цвет полоски при ударе", new Color(255, 90, 90).getRGB());
    public static final SizeSetting size = new SizeSetting("Размер", 2, 1, 10, 0.6f, 1.8f);
    public static final NumberSetting distance = new NumberSetting("Дистанция", 3.0f, 1.0f, 4.0f, 0.5f);

    public TargetHUD() {
        customHealthBarColor.setVisible(() -> true);
        healthBarColor.setVisible(customHealthBarColor::get);
        healthBarGradient.setVisible(() -> true);
        healthBarGradientStart.setVisible(() -> healthBarGradient.get() && !customHealthBarColor.get());
        healthBarGradientEnd.setVisible(TargetHUD.healthBarGradient::get);
        customHitHealthBarColor.setVisible(customHealthBarColor::get);
        onlyCritHitHealthBarColor.setVisible(() -> customHealthBarColor.get() && customHitHealthBarColor.get());
        hitHealthBarColor.setVisible(() -> customHealthBarColor.get() && customHitHealthBarColor.get());
        addSettings(size, mode, shake, useClientColor, customHealthBarColor, healthBarColor, customHitHealthBarColor, onlyCritHitHealthBarColor, hitHealthBarColor, healthBarGradient, healthBarGradientStart, healthBarGradientEnd, distance);
    }

    @Override
    public void onEvent(Event event) {
        if (!(event instanceof EventHit hit)) {
            return;
        }

        Entity target = hit.getTarget();
        if (target == null) {
            return;
        }

        hitMap.put(target.getUuid(), new HitInfo(System.currentTimeMillis(), hit.isCrit()));
        hitMap.entrySet().removeIf(entry -> System.currentTimeMillis() - entry.getValue().time > HIT_COLOR_DURATION);
    }

    public static boolean isRecentHit(UUID uuid) {
        return getHitInfo(uuid) != null;
    }

    public static boolean isRecentCritHit(UUID uuid) {
        HitInfo info = getHitInfo(uuid);
        return info != null && info.isCrit;
    }

    public int getSize() {
        return size.getLevel();
    }

    private static HitInfo getHitInfo(UUID uuid) {
        HitInfo info = hitMap.get(uuid);
        if (info == null) {
            return null;
        }
        if (System.currentTimeMillis() - info.time > HIT_COLOR_DURATION) {
            hitMap.remove(uuid);
            return null;
        }
        return info;
    }

    private static class HitInfo {
        private final long time;
        private final boolean isCrit;

        private HitInfo(long time, boolean isCrit) {
            this.time = time;
            this.isCrit = isCrit;
        }
    }

    public static float getDistance() {
        return distance.getFloat();
    }
}
