package fun.nightvisuals.module.visuals;

import fun.nightvisuals.event.Event;
import fun.nightvisuals.event.impl.EventHit;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.settings.BooleanSetting;
import fun.nightvisuals.settings.ColorSetting;
import fun.nightvisuals.utils.EntityUtils;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

import java.awt.Color;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@ModuleRegister(name = "HitColor", description = "Цвет подсветки при ударе", category = Module.Category.VISUALS)
public class HitColor extends Module {

    public static BooleanSetting onlyCrit = new BooleanSetting("Только криты", false);
    public static BooleanSetting useCritColor = new BooleanSetting("Разный цвет крита", true);
    public static ColorSetting normalColor = new ColorSetting("Цвет удара", new Color(255, 80, 80).getRGB());
    public static ColorSetting critColor = new ColorSetting("Цвет крита", new Color(255, 150, 0).getRGB());

    public static final Map<UUID, HitInfo> hitMap = new ConcurrentHashMap<>();
    public static final ThreadLocal<UUID> currentRenderUUID = new ThreadLocal<>();
    private static final long HIT_DURATION = 550L;

    public HitColor() {
        addSettings(onlyCrit, useCritColor, normalColor, critColor);
        critColor.setVisible(useCritColor::get);
    }

    @Override
    public void onEvent(Event event) {
        if (!isEnabled()) return;
        if (!ConfigFetcher.getBool("hitColor")) return;

        if (event instanceof EventHit hit) {
            handleHit(hit);
        }
    }

    private void handleHit(EventHit hit) {
        if (onlyCrit.get() && !hit.isCrit()) return;

        Entity target = hit.getTarget();
        if (target == null) return;

        if (target instanceof LivingEntity living) {
            if (!EntityUtils.isValidTarget(living, true, true)) {
                return;
            }
        }

        hitMap.put(target.getUuid(), new HitInfo(System.currentTimeMillis(), hit.isCrit()));
        hitMap.entrySet().removeIf(e -> System.currentTimeMillis() - e.getValue().time > HIT_DURATION);
    }

    public static boolean isHit(UUID uuid) {
        HitInfo info = hitMap.get(uuid);
        if (info == null) return false;
        if (System.currentTimeMillis() - info.time > HIT_DURATION) {
            hitMap.remove(uuid);
            return false;
        }
        return true;
    }

    public static float[] getColorRGB(UUID uuid) {
        HitInfo info = hitMap.get(uuid);
        Color color;
        if (info != null && useCritColor.get() && info.isCrit) {
            color = critColor.getJavaColor();
        } else {
            color = normalColor.getJavaColor();
        }

        float progress = info != null ? (System.currentTimeMillis() - info.time) / (float) HIT_DURATION : 0f;
        float alpha = Math.max(0f, 1f - progress);
        return new float[]{
                color.getRed() / 255f,
                color.getGreen() / 255f,
                color.getBlue() / 255f,
                alpha
        };
    }

    public static float getOverlayAlpha(UUID uuid) {
        HitInfo info = hitMap.get(uuid);
        if (info == null) return 0f;

        float progress = (System.currentTimeMillis() - info.time) / (float) HIT_DURATION;
        float alpha = Math.max(0f, 1f - progress);
        return (float) Math.sqrt(alpha) * 0.85f;
    }

    public static class HitInfo {
        public final long time;
        public final boolean isCrit;

        public HitInfo(long time, boolean isCrit) {
            this.time = time;
            this.isCrit = isCrit;
        }
    }
}