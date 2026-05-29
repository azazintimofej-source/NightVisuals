package fun.nightvisuals.gui.utils;

import fun.nightvisuals.render.utils.MathUtils;
import net.minecraft.util.math.MathHelper;

public final class GuiScrollHelper {

    private GuiScrollHelper() {}

    public static float wheel(float target, double amount, float step, float min, float max) {
        float impulse = (float) amount * step;
        float boosted = impulse * (Math.abs(amount) > 1.0 ? 1.15f : 1.0f);
        return MathHelper.clamp(target - boosted, min, max);
    }

    public static float smooth(float current, float target, float speed) {
        float adaptive = (float) MathUtils.lerp(speed, Math.min(0.34f, speed + 0.12f), Math.min(1.0f, Math.abs(target - current) / 80f));
        float next = MathHelper.lerp(adaptive, current, target);
        return Math.abs(target - next) < 0.35f ? target : next;
    }
}
