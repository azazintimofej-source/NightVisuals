package fun.nightvisuals.hud;

import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.color.ColorUtils;
import net.minecraft.client.util.math.MatrixStack;

public final class HudIcons {

    public enum Type {
        CLOCK, POTION, KEYBOARD, COMPASS, LIST, BRAND
    }

    private HudIcons() {}

    public static void draw(MatrixStack ms, Type type, float x, float y, float size, int accent, float alpha) {
        int fill = Render.reAlpha(ColorUtils.lerp(accent, 0xFFFFFFFF, 0.12f), alpha);
        int soft = Render.reAlpha(ColorUtils.lerp(accent, 0xFFFFFFFF, 0.38f), alpha * 0.85f);
        int dim = Render.reAlpha(ColorUtils.lerp(accent, 0xFF000000, 0.35f), alpha * 0.7f);

        switch (type) {
            case CLOCK -> drawClock(ms, x, y, size, fill, soft, dim);
            case POTION -> drawPotion(ms, x, y, size, fill, soft, dim);
            case KEYBOARD -> drawKeyboard(ms, x, y, size, fill, soft, dim);
            case COMPASS -> drawCompass(ms, x, y, size, fill, soft, dim);
            case LIST -> drawList(ms, x, y, size, fill, soft, dim);
            case BRAND -> drawBrand(ms, x, y, size, fill, soft, dim);
        }
    }

    private static void drawClock(MatrixStack ms, float x, float y, float s, int fill, int soft, int dim) {
        float cx = x + s * 0.5f;
        float cy = y + s * 0.5f;
        float d = s * 0.9f;
        float left = cx - d * 0.5f;
        float top = cy - d * 0.5f;
        float r = d * 0.5f;
        Render.roundedRectRing(ms, left, top, d, d, r, 1.15f, soft);
        float handW = 1.25f;
        Render.roundedRect(ms, cx - handW * 0.5f, cy - d * 0.3f, handW, d * 0.3f, 0.4f, fill);
        Render.roundedRect(ms, cx - handW * 0.5f, cy - handW * 0.5f, d * 0.34f, handW, 0.4f, fill);
        Render.roundedRect(ms, cx - 0.7f, cy - 0.7f, 1.4f, 1.4f, 0.6f, fill);
    }

    private static void drawPotion(MatrixStack ms, float x, float y, float s, int fill, int soft, int dim) {
        float bodyW = s * 0.52f;
        float bodyH = s * 0.58f;
        float bodyX = x + (s - bodyW) * 0.5f;
        float bodyY = y + s * 0.34f;
        Render.roundedRect(ms, bodyX, bodyY, bodyW, bodyH, 2.2f, soft);
        Render.roundedRect(ms, bodyX + 0.9f, bodyY + 1.2f, bodyW - 1.8f, bodyH * 0.55f, 1.6f, fill);
        float neckW = bodyW * 0.38f;
        float neckX = x + (s - neckW) * 0.5f;
        Render.roundedRect(ms, neckX, y + s * 0.18f, neckW, s * 0.2f, 1.2f, dim);
        Render.roundedRect(ms, neckX - 0.6f, y + s * 0.12f, neckW + 1.2f, s * 0.1f, 0.8f, soft);
        Render.roundedRect(ms, bodyX + bodyW * 0.22f, bodyY + bodyH - 1.5f, bodyW * 0.56f, 1.2f, 0.5f, dim);
    }

    private static void drawKeyboard(MatrixStack ms, float x, float y, float s, int fill, int soft, int dim) {
        Render.roundedRect(ms, x + 0.4f, y + 0.6f, s - 0.8f, s - 1.0f, 2.0f, dim);
        Render.roundedRect(ms, x + 0.7f, y + 0.9f, s - 1.4f, s - 1.6f, 1.6f, soft);
        float key = Math.max(1.1f, s * 0.17f);
        float gap = Math.max(0.55f, s * 0.11f);
        float startX = x + (s - (key * 3f + gap * 2f)) * 0.5f;
        float startY = y + (s - (key * 2f + gap)) * 0.5f + 0.2f;
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 3; col++) {
                float kx = startX + col * (key + gap);
                float ky = startY + row * (key + gap);
                Render.roundedRect(ms, kx, ky, key, key, key * 0.35f, row == 0 && col == 1 ? fill : soft);
            }
        }
    }

    private static void drawCompass(MatrixStack ms, float x, float y, float s, int fill, int soft, int dim) {
        float r = s * 0.44f;
        float cx = x + s * 0.5f;
        float cy = y + s * 0.5f;
        Render.roundedRectRing(ms, cx - r, cy - r, r * 2f, r * 2f, r, 1.0f, soft);
        Render.roundedRect(ms, cx - 0.5f, cy - r + 0.8f, 1.0f, r * 0.9f, 0.35f, fill);
        Render.roundedRect(ms, cx - r * 0.55f, cy - 0.55f, r * 1.1f, 1.0f, 0.35f, dim);
        Render.roundedRect(ms, cx - 0.65f, cy - r * 0.35f, 1.3f, r * 0.45f, 0.5f, fill);
    }

    private static void drawList(MatrixStack ms, float x, float y, float s, int fill, int soft, int dim) {
        float barW = Math.max(1.4f, s * 0.2f);
        float gap = Math.max(1.2f, s * 0.14f);
        float baseX = x + s * 0.22f;
        float baseY = y + s * 0.18f;
        float[] heights = {0.55f, 0.78f, 0.42f};
        for (int i = 0; i < 3; i++) {
            float h = s * heights[i];
            float by = baseY + (s - h) * 0.5f;
            int c = i == 1 ? fill : (i == 0 ? soft : dim);
            Render.roundedRect(ms, baseX + i * (barW + gap), by, barW, h, barW * 0.45f, c);
        }
    }

    private static void drawBrand(MatrixStack ms, float x, float y, float s, int fill, int soft, int dim) {
        float d = s * 0.72f;
        float ox = x + (s - d) * 0.5f;
        float oy = y + (s - d) * 0.5f;
        Render.roundedRect(ms, ox, oy, d, d, 2.4f, soft);
        Render.roundedRect(ms, ox + d * 0.22f, oy + d * 0.18f, d * 0.22f, d * 0.64f, 1.0f, fill);
        Render.roundedRect(ms, ox + d * 0.48f, oy + d * 0.18f, d * 0.22f, d * 0.64f, 1.0f, fill);
        Render.roundedRect(ms, ox + d * 0.34f, oy + d * 0.52f, d * 0.34f, d * 0.3f, 0.8f, dim);
    }
}
