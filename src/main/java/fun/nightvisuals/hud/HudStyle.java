package fun.nightvisuals.hud;

import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.color.ColorUtils;
import fun.nightvisuals.render.shader.ShaderRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;

import static fun.nightvisuals.render.font.UIFont.fontNormal;

public final class HudStyle {

    public static final float PANEL_RADIUS = 10f;
    /** Y where list rows / effects start (small gap under the title, not flush). */
    public static final float CONTENT_TOP = 23f;
    public static final float HEADER_HEIGHT = CONTENT_TOP;

    private static final float HEADER_TEXT_Y = 5f;
    private static final float TITLE_SCALE = 0.85f;

    private HudStyle() {}

    private static float titleBlockHeight() {
        if (fontNormal == null) return 11f;
        return fontNormal.getHeight() * TITLE_SCALE;
    }

    private static float titleCenterY() {
        return HEADER_TEXT_Y + titleBlockHeight() * 0.5f;
    }

    public static void drawPanelShell(MatrixStack ms, float w, float h, float alpha, int bgColor, int cardColor, int accent) {
        int finalBg = (bgColor & 0x00FFFFFF) | ((int) (255 * alpha * 0.95f) << 24);
        int finalCard = (cardColor & 0x00FFFFFF) | ((int) (255 * alpha * 0.5f) << 24);

        Render.roundedRect(ms, 0, 0, w, h, PANEL_RADIUS, finalBg);
        Render.roundedRect(ms, -0.5f, -0.5f, w + 1, h + 1, PANEL_RADIUS + 0.5f, finalCard);
    }

    public static void drawCenteredHeader(MatrixStack ms, DrawContext context, String title,
                                          float panelWidth, float alpha, int textColor) {
        if (fontNormal == null) return;

        float titleW = fontNormal.getWidth(title) * TITLE_SCALE;
        ms.push();
        ms.translate((panelWidth - titleW) * 0.5f, HEADER_TEXT_Y, 0);
        ms.scale(TITLE_SCALE, TITLE_SCALE, 1f);
        fontNormal.draw(context, title, 0, 0, Render.reAlpha(textColor, alpha));
        ms.pop();
    }

    /** Icon pinned to the left; title centered on the panel. */
    public static void drawHeaderWithIconLeft(MatrixStack ms, DrawContext context, String title,
                                            HudIcons.Type icon, float panelWidth, float alpha,
                                            int accent, int textColor) {
        drawHeaderWithIconLeft(ms, context, title, icon, panelWidth, alpha, accent, textColor, 0f);
    }

    /** Icon pinned to the left; title centered on the panel. textYOffset shifts the title up (negative) or down (positive). */
    public static void drawHeaderWithIconLeft(MatrixStack ms, DrawContext context, String title,
                                            HudIcons.Type icon, float panelWidth, float alpha,
                                            int accent, int textColor, float textYOffset) {
        if (fontNormal == null) return;

        float iconSize = 9f;
        float badgePad = 3f;
        float badgeSize = iconSize + badgePad * 2f;
        float groupX = 7f;
        float badgeTop = titleCenterY() - badgeSize * 0.5f;
        float iconX = groupX + badgePad;
        float iconY = badgeTop + badgePad;

        int badgeBg = ColorUtils.withAlpha(ColorUtils.lerp(accent, 0xFF000000, 0.62f), (int) (alpha * 210f));
        int badgeRing = ColorUtils.withAlpha(ColorUtils.lerp(accent, 0xFFFFFFFF, 0.28f), (int) (alpha * 95f));

        Render.roundedRect(ms, groupX, badgeTop, badgeSize, badgeSize, badgeSize * 0.35f, badgeBg);
        Render.roundedRect(ms, groupX - 0.35f, badgeTop - 0.35f, badgeSize + 0.7f, badgeSize + 0.7f, badgeSize * 0.38f, badgeRing);
        HudIcons.draw(ms, icon, iconX, iconY, iconSize, accent, alpha);

        float titleW = fontNormal.getWidth(title) * TITLE_SCALE;
        ms.push();
        ms.translate((panelWidth - titleW) * 0.5f, HEADER_TEXT_Y + textYOffset, 0);
        ms.scale(TITLE_SCALE, TITLE_SCALE, 1f);
        fontNormal.draw(context, title, 0, 0, Render.reAlpha(textColor, alpha));
        ms.pop();
    }

    public static void drawHeaderLine(MatrixStack ms, float lineX, float lineY, float lineW, float alpha, int accent) {
        int dim = ColorUtils.withAlpha(0xFF2F2646, (int) (alpha * 165f));
        int center = ColorUtils.withAlpha(ColorUtils.lerp(accent, 0xFFFFFFFF, 0.18f), (int) (alpha * 255f));
        int edge = ColorUtils.withAlpha(ColorUtils.lerp(accent, 0xFF6B4ED9, 0.35f), (int) (alpha * 78f));
        float halfW = lineW / 2f;
        float lineHeight = 1.55f;
        float radius = 0.9f;
        float overlap = 1.1f;
        Render.roundedRect(ms, lineX, lineY, lineW, lineHeight, radius, dim);
        ShaderRenderer.drawRoundedHorizontalGradient(Render.ctx(ms), lineX, lineY, halfW + overlap, lineHeight, radius, dim, center);
        ShaderRenderer.drawRoundedHorizontalGradient(Render.ctx(ms), lineX + halfW - overlap, lineY, halfW + overlap, lineHeight, radius, center, edge);
    }

    public static void drawRowDivider(MatrixStack ms, float x, float y, float w, float alpha) {
        int line = ColorUtils.withAlpha(0xFF3A3350, (int) (alpha * 55f));
        Render.roundedRect(ms, x, y, w, 0.8f, 0.4f, line);
    }

    public static void drawAccentDot(MatrixStack ms, float x, float y, int accent, float alpha) {
        int glow = ColorUtils.withAlpha(accent, (int) (alpha * 90f));
        int core = ColorUtils.withAlpha(ColorUtils.lerp(accent, 0xFFFFFFFF, 0.15f), (int) (alpha * 220f));
        Render.roundedRect(ms, x - 0.6f, y - 0.6f, 3.2f, 3.2f, 1.4f, glow);
        Render.roundedRect(ms, x, y, 2f, 2f, 0.9f, core);
    }

    public static int getPanelColor(int baseColor, boolean useClientColor) {
        return useClientColor ? ClientColor.getPanelColor() : mix(baseColor, 0xFF000000, 0.78f);
    }

    public static int getCardColor(int baseColor, boolean useClientColor) {
        return useClientColor ? ClientColor.getCardColor() : mix(baseColor, 0xFFFFFFFF, 0.18f);
    }

    public static int getTextColor(int baseColor, boolean useClientColor) {
        return useClientColor ? ClientColor.getTextColor() : mix(0xFFFFFFFF, baseColor, 0.08f);
    }

    public static int getSubTextColor(int baseColor, boolean useClientColor) {
        return useClientColor ? ClientColor.getSubTextColor() : mix(0xFFFFFFFF, baseColor, 0.26f);
    }

    public static int mix(int base, int accent, float factor) {
        factor = MathHelper.clamp(factor, 0f, 1f);
        int br = (base >> 16) & 0xFF;
        int bg = (base >> 8) & 0xFF;
        int bb = base & 0xFF;
        int ar = (accent >> 16) & 0xFF;
        int ag = (accent >> 8) & 0xFF;
        int ab = accent & 0xFF;
        int r = (int) (br + (ar - br) * factor);
        int g = (int) (bg + (ag - bg) * factor);
        int b = (int) (bb + (ab - bb) * factor);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}
