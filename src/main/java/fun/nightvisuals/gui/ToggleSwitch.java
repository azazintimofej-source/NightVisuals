package fun.nightvisuals.gui;

import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.color.ColorUtils;
import fun.nightvisuals.render.core.RenderContext;
import fun.nightvisuals.render.effects.GlowRenderer;
import fun.nightvisuals.render.effects.ShadowRenderer;
import fun.nightvisuals.render.shader.ShaderRenderer;

public final class ToggleSwitch {

    private ToggleSwitch() {}

    // ===== LOADER STYLE: slightly larger toggle =====
    private static final float TRACK_W = 20f;   // was 18
    private static final float TRACK_H = 10f;   // was 9
    private static final float KNOB_R  = 3.6f;  // was 3.4
    private static final float KNOB_TRAVEL = TRACK_W - KNOB_R * 2f - 2f;

    public static void render(RenderContext ctx, float x, float y, float toggle,
                              int accent, float alpha, float time, int index) {
        int a = (int) (alpha * 255f);

        int trackOff = ClientColor.getTrackOffColor();
        int trackOn  = accent;
        int trackColor = ColorUtils.lerp(trackOff, trackOn, toggle);

        if (ClientColor.isModern()) {
            renderModern(ctx, x, y, toggle, trackColor, accent, a, alpha);
        } else {
            renderNeon(ctx, x, y, toggle, trackColor, accent, a, alpha, time, index);
        }
    }

    private static void renderModern(RenderContext ctx, float x, float y, float toggle,
                                     int trackColor, int accent, int a, float alpha) {
        // ===== LOADER STYLE: deeper shadow =====
        ShadowRenderer.draw(ctx, x - 1f, y - 0.5f, TRACK_W + 2f, TRACK_H + 2f, TRACK_H / 2f + 1f,
                ColorUtils.withAlpha(ClientColor.getModernElevationColor(), (int) (alpha * 70f)), 2, 1.2f);

        ShaderRenderer.drawRounded(ctx, x, y, TRACK_W, TRACK_H, TRACK_H / 2f,
                ColorUtils.withAlpha(trackColor, (int) (a * 0.85f)));

        // ===== LOADER STYLE: border on track =====
        ShaderRenderer.drawRoundedWithBorder(ctx, x, y, TRACK_W, TRACK_H, TRACK_H / 2f,
                ColorUtils.TRANSPARENT, 0.5f,
                ColorUtils.withAlpha(ClientColor.getBorderColor(), (int) (a * 0.25f)));

        float knobX = x + KNOB_R + 1f + KNOB_TRAVEL * toggle;
        float knobY = y + TRACK_H / 2f;
        int knobColor = ColorUtils.lerp(ClientColor.getKnobOffColor(), ClientColor.getKnobColor(), toggle);

        ShadowRenderer.draw(ctx, knobX - KNOB_R - 1f, knobY - KNOB_R - 0.5f,
                KNOB_R * 2f + 2f, KNOB_R * 2f + 2f, KNOB_R + 1f,
                ColorUtils.withAlpha(0x44000000, (int) (alpha * 90f)), 2, 1.2f);
        Render.roundedRect(ctx, knobX - KNOB_R, knobY - KNOB_R, KNOB_R * 2f, KNOB_R * 2f, KNOB_R,
                ColorUtils.withAlpha(knobColor, a));

        // ===== LOADER STYLE: glow when on =====
        if (toggle > 0.1f) {
            GlowRenderer.drawSoft(ctx, knobX - KNOB_R - 2f, knobY - KNOB_R - 2f,
                    KNOB_R * 2f + 4f, KNOB_R * 2f + 4f, KNOB_R + 2f,
                    ColorUtils.withAlpha(accent, (int) (toggle * alpha * 50f)), 4f);
        }
    }

    private static void renderNeon(RenderContext ctx, float x, float y, float toggle,
                                   int trackColor, int accent, int a, float alpha, float time, int index) {
        ShaderRenderer.drawRounded(ctx, x, y, TRACK_W, TRACK_H, TRACK_H / 2f,
                ColorUtils.withAlpha(trackColor, a));

        // ===== LOADER STYLE: border =====
        ShaderRenderer.drawRoundedWithBorder(ctx, x, y, TRACK_W, TRACK_H, TRACK_H / 2f,
                ColorUtils.TRANSPARENT, 0.5f,
                ColorUtils.withAlpha(ClientColor.getBorderColor(), (int) (a * 0.2f)));

        if (toggle > 0.05f) {
            float pulse = 0.75f + 0.25f * (float) Math.sin(time * 2.2f + index * 0.7f);
            GlowRenderer.drawSoft(ctx, x - 1.5f, y - 1.5f, TRACK_W + 3f, TRACK_H + 3f,
                    TRACK_H / 2f + 1f,
                    ColorUtils.withAlpha(accent, (int) (toggle * alpha * 55f * pulse)), 4f);
        }

        float knobX = x + KNOB_R + 1f + KNOB_TRAVEL * toggle;
        float knobY = y + TRACK_H / 2f;
        int knobColor = ColorUtils.lerp(ClientColor.getKnobOffColor(), ClientColor.getKnobColor(), toggle);

        if (toggle > 0.05f) {
            GlowRenderer.drawSoft(ctx, knobX - KNOB_R - 2f, knobY - KNOB_R - 2f,
                    KNOB_R * 2f + 4f, KNOB_R * 2f + 4f, KNOB_R + 2f,
                    ColorUtils.withAlpha(accent, (int) (toggle * alpha * 90f)), 5f);
        }

        Render.roundedRect(ctx, knobX - KNOB_R, knobY - KNOB_R, KNOB_R * 2f, KNOB_R * 2f, KNOB_R,
                ColorUtils.withAlpha(knobColor, a));
    }
}
