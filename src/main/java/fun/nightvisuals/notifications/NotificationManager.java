package fun.nightvisuals.notifications;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.gui.utils.GuiStyle;
import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.color.ColorUtils;
import fun.nightvisuals.render.core.RenderContext;
import fun.nightvisuals.render.shader.ShaderRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import static fun.nightvisuals.render.font.UIFont.fontSmall;
import static fun.nightvisuals.render.font.UIFont.init;

public final class NotificationManager {

    public enum Type { SUCCESS, ERROR, INFO, BIND }

    public enum Icon { NONE, FRIEND, CONFIG, BIND }

    private static final class Notification {
        private final String text;
        private final Type type;
        private final Icon icon;
        private final long createdAt;
        private final long duration;
        private final float textWidth;
        private float animAlpha;
        private float animY;
        private boolean animInitialized;

        private Notification(String title, String message, Type type, Icon icon, long duration) {
            String t = sanitize(title, "");
            String m = sanitize(message, "");
            if (!t.isEmpty() && !m.isEmpty()) {
                this.text = t + ": " + m;
            } else if (!t.isEmpty()) {
                this.text = t;
            } else {
                this.text = m.isEmpty() ? "Notification" : m;
            }
            this.type = type;
            this.icon = icon;
            this.duration = Math.max(duration, 1000L);
            this.createdAt = System.currentTimeMillis();
            this.textWidth = fontSmall != null ? fontSmall.getWidth(this.text) * TEXT_SCALE : 80f;
            this.animAlpha = 0f;
            this.animInitialized = false;
        }

        private float getTargetAlpha() {
            long age = System.currentTimeMillis() - createdAt;
            float fadeIn = 200f;
            float fadeOut = 300f;
            float visibleUntil = duration - fadeOut;
            if (age <= fadeIn) return MathHelper.clamp(age / fadeIn, 0f, 1f);
            if (age <= visibleUntil) return 1f;
            return MathHelper.clamp(1f - ((age - visibleUntil) / fadeOut), 0f, 1f);
        }

        private boolean isExpired() {
            return System.currentTimeMillis() - createdAt > duration + 100L;
        }
    }

    private static final List<Notification> NOTIFICATIONS = new ArrayList<>();
    private static final int MAX_NOTIFICATIONS = 4;
    private static final long DEFAULT_DURATION = 2200L;

    private static final float TEXT_SCALE = 0.56f;
    private static final float PAD_X = 10f;
    private static final float PAD_Y = 4f;
    private static final float HEIGHT = 14f;
    private static final float RADIUS = 7f;
    private static final float GAP = 3f;
    private static final float BOTTOM_OFFSET = 48f;
    private static final float ICON_SIZE = 8f;
    private static final float ICON_PAD = 4f;

    private NotificationManager() {}

    public static void show(String title, String message, Type type) {
        show(title, message, type, Icon.NONE);
    }

    public static void show(String title, String message, Type type, Icon icon) {
        ensureFonts();
        if (fontSmall == null) return;

        synchronized (NOTIFICATIONS) {
            if (NOTIFICATIONS.size() >= MAX_NOTIFICATIONS) {
                NOTIFICATIONS.remove(0);
            }
            NOTIFICATIONS.add(new Notification(title, message, type, icon, DEFAULT_DURATION));
        }
    }

    public static void render(DrawContext context) {
        ensureFonts();
        if (fontSmall == null) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.player == null) return;
        MatrixStack matrices = context.getMatrices();

        int screenW = mc.getWindow().getScaledWidth();
        int screenH = mc.getWindow().getScaledHeight();
        float centerX = screenW / 2f;
        float baseY = screenH - 38f;

        RenderSystem.disableDepthTest();

        matrices.push();
        matrices.translate(0f, 0f, 1000f);

        synchronized (NOTIFICATIONS) {
            Iterator<Notification> it = NOTIFICATIONS.iterator();
            while (it.hasNext()) {
                if (it.next().isExpired()) it.remove();
            }

            float drawY = baseY;
            for (int i = NOTIFICATIONS.size() - 1; i >= 0; i--) {
                Notification n = NOTIFICATIONS.get(i);

                float targetAlpha = n.getTargetAlpha();
                n.animAlpha = MathHelper.lerp(0.15f, n.animAlpha, targetAlpha);
                if (n.animAlpha < 0.01f) continue;

                float iconSpace = n.icon != Icon.NONE ? ICON_SIZE + ICON_PAD : 0f;
                float width = n.textWidth + PAD_X * 2 + iconSpace;
                float x = centerX - width / 2f;
                float targetY = drawY - HEIGHT;

                if (!n.animInitialized) {
                    n.animY = targetY + 8f;
                    n.animInitialized = true;
                }
                n.animY = MathHelper.lerp(0.14f, n.animY, targetY);

                drawNotification(context, n, x, n.animY, width, HEIGHT, n.animAlpha);
                drawY = targetY - GAP;
            }
        }

        matrices.pop();

        RenderSystem.enableDepthTest();
    }

    private static void drawNotification(DrawContext context, Notification n,
                                         float x, float y, float w, float h, float alpha) {
        MatrixStack matrices = context.getMatrices();
        RenderContext ctx = Render.ctx(context);
        int accent = accentFor(n.type);

        boolean hasIcon = n.icon != Icon.NONE;
        float iconSpace = hasIcon ? ICON_SIZE + ICON_PAD : 0f;

        float totalContentW = n.textWidth + iconSpace;
        float boxW = totalContentW + PAD_X * 2;
        float boxX = x + (w - boxW) / 2f + (w - boxW) * 0.5f;
        float adjustedW = n.textWidth + PAD_X * 2 + iconSpace;
        float adjustedX = (MinecraftClient.getInstance().getWindow().getScaledWidth() - adjustedW) / 2f;

        int bg = ColorUtils.withAlpha(
                ColorUtils.overlay(ClientColor.getPanelColor(), ColorUtils.withAlpha(accent, 12)),
                (int) (alpha * 220f)
        );
        ShaderRenderer.drawRounded(ctx, adjustedX, y, adjustedW, h, RADIUS, bg);

        int border = ColorUtils.withAlpha(
                ColorUtils.lerp(ClientColor.getBorderColor(), accent, 0.25f),
                (int) (alpha * 90f)
        );
        ShaderRenderer.drawRoundedWithBorder(ctx, adjustedX, y, adjustedW, h, RADIUS, ColorUtils.TRANSPARENT, 0.5f, border);

        // Иконка
        float contentX = adjustedX + PAD_X;
        if (hasIcon) {
            float iconX = contentX;
            float iconCy = y + h / 2f;
            int iconColor = ColorUtils.withAlpha(accent, (int) (alpha * 255f));
            drawIcon(ctx, n.icon, iconX, iconCy, iconColor);
            contentX += iconSpace;
        }

        // Текст
        int textColor = ColorUtils.withAlpha(GuiStyle.text(), (int) (alpha * 255f));
        float textY = y + (h - fontSmall.getHeight() * TEXT_SCALE * 0.5f) / 2f - 1.8f;

        matrices.push();
        matrices.translate(contentX, textY, 0f);
        matrices.scale(TEXT_SCALE, TEXT_SCALE, 1f);
        fontSmall.draw(context, n.text, 0f, 0f, textColor);
        matrices.pop();

        // Прогресс Бар
        float progress = MathHelper.clamp(1f - ((float) (System.currentTimeMillis() - n.createdAt) / n.duration), 0f, 1f);
        float barW = (adjustedW - 8f) * progress;
        if (barW > 0.5f) {
            ShaderRenderer.drawRounded(ctx, adjustedX + 4f, y + h - 2f, barW, 1f, 0.5f,
                    ColorUtils.withAlpha(accent, (int) (alpha * 140f)));
        }
    }

    private static void drawIcon(RenderContext ctx, Icon icon, float x, float cy, int color) {
        switch (icon) {
            case FRIEND -> {
                // Голова
                Render.roundedRect(ctx, x, cy - 4.5f, 4.5f, 4.5f, 1.2f, color);
                // Тело
                Render.roundedRect(ctx, x - 0.8f, cy + 1f, 6f, 2.8f, 1.2f, color);
            }
            case CONFIG -> {
                // Документ
                Render.roundedRect(ctx, x, cy - 4f, 6f, 8f, 1.2f, color);
                int lineColor = ColorUtils.withAlpha(ColorUtils.darken(color, 0.4f), (int) (((color >> 24) & 0xFF) * 0.7f));
                Render.rect(ctx, x + 1.5f, cy - 1f, 3f, 0.8f, lineColor);
                Render.rect(ctx, x + 1.5f, cy + 1f, 2.5f, 0.8f, lineColor);
            }
            case BIND -> {
                // Клавиша
                Render.roundedRect(ctx, x, cy - 3.5f, 7f, 7f, 1.5f, color);
                int inner = ColorUtils.withAlpha(ColorUtils.darken(color, 0.3f), (int) (((color >> 24) & 0xFF) * 0.6f));
                Render.roundedRect(ctx, x + 1.5f, cy - 2f, 4f, 4f, 1f, inner);
            }
            default -> {}
        }
    }

    private static int accentFor(Type type) {
        return switch (type) {
            case SUCCESS -> 0xFF4FDCA0;
            case ERROR -> 0xFFFF6E86;
            case BIND -> ColorUtils.lerp(ClientColor.getAccentColor(), 0xFFFFFFFF, 0.16f);
            case INFO -> ClientColor.getAccentColor();
        };
    }

    private static String sanitize(String value, String fallback) {
        if (value == null) return fallback;
        String cleaned = value.trim();
        return cleaned.isEmpty() ? fallback : cleaned;
    }

    private static void ensureFonts() {
        if (fontSmall == null) {
            init();
        }
    }
}
