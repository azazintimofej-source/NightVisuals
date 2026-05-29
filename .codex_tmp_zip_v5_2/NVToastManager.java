package fun.nightvisuals.gui.utils;

import fun.nightvisuals.gui.menu.MenuState;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.color.ColorUtils;
import fun.nightvisuals.render.font.UIFont;
import fun.nightvisuals.gui.menu.MenuVisuals;
import net.minecraft.client.util.math.MatrixStack;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class NVToastManager {
    private NVToastManager() {}

    private static final List<Toast> toasts = new ArrayList<>();
    private static final float LIFETIME = 2.2f;
    private static final float FADE_IN  = 0.25f;
    private static final float FADE_OUT = 0.45f;
    private static final float MAX_W    = 220f;
    private static final float H        = 26f;
    private static final float GAP      = 4f;
    private static final float MARGIN_R = 10f;
    private static final float MARGIN_T = 10f;

    public static void show(String text) {
        toasts.add(new Toast(text, System.currentTimeMillis()));
    }

    public static void render(MatrixStack matrices, int screenW) {
        float y = MARGIN_T;
        Iterator<Toast> it = toasts.iterator();
        while (it.hasNext()) {
            Toast t = it.next();
            float age = (System.currentTimeMillis() - t.born) / 1000f;
            if (age > LIFETIME) { it.remove(); continue; }
            float alpha;
            if (age < FADE_IN) alpha = age / FADE_IN;
            else if (age > LIFETIME - FADE_OUT) alpha = (LIFETIME - age) / FADE_OUT;
            else alpha = 1f;
            alpha = Math.max(0f, Math.min(1f, alpha));

            MenuState.ThemePreset theme = MenuState.theme();
            float x = screenW - MARGIN_R - MAX_W + (1f - alpha) * 30f;
            int bg = ColorUtils.withAlpha(theme.panelColor, 0.75f * alpha);
            int edge = ColorUtils.withAlpha(theme.accent, 0.5f * alpha);
            Render.roundedRect(matrices, x, y, MAX_W, H, 8f, bg);
            Render.roundedBorder(matrices, x, y, MAX_W, H, 8f, 0.7f, edge);
            MenuVisuals.drawScaledText(matrices, UIFont.fontSmall, t.text,
                    x + 10f, y + 8f, 0.65f, ColorUtils.withAlpha(0xFFE8EEFF, alpha * 0.92f));
            y += H + GAP;
        }
    }

    private static class Toast {
        final String text;
        final long born;
        Toast(String t, long b) { text = t; born = b; }
    }
}
