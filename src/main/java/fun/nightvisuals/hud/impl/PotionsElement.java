package fun.nightvisuals.hud.impl;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.hud.HudElement;
import fun.nightvisuals.hud.HudStyle;
import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.hud.Potions;
import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.protection.ConfigFetcher;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffectUtil;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static fun.nightvisuals.render.font.UIFont.fontNormal;
import static fun.nightvisuals.render.font.UIFont.fontSmall;

public class PotionsElement implements HudElement {
    private int x = 10, y = 50;
    private float width = 120, height = 20;
    private float stableWidth = 120f;
    private float globalAnim = 0f;
    private boolean wasHidden = true;
    private final MinecraftClient mc = MinecraftClient.getInstance();
    private final List<EffectData> animatedEffects = new ArrayList<>();

    private final Map<String, ScrollState> scrollStates = new HashMap<>();
    private final Map<String, TimerFadeState> timerFadeStates = new HashMap<>();

    private static class EffectData {
        StatusEffectInstance instance;
        float alpha = 0f;
        float visualY = 0f;
        float targetY = 0f;

        EffectData(StatusEffectInstance instance, float startY) {
            this.instance = instance;
            this.visualY = startY;
            this.targetY = startY;
        }
    }

    private static class ScrollState {
        float currentOffset = 0f;
        float targetOffset = 0f;
        long lastUpdateTime = 0;
        long pauseStartTime = 0;
        boolean pausing = true;
        boolean scrollingForward = true;

        private static final float SCROLL_SPEED = 0.04f;
        private static final long PAUSE_DURATION_MS = 1500;
        private static final float SNAP_THRESHOLD = 0.5f;

        void update(float overflowWidth) {
            long now = System.currentTimeMillis();
            if (lastUpdateTime == 0) {
                lastUpdateTime = now;
                pauseStartTime = now;
            }

            float deltaMs = Math.min(now - lastUpdateTime, 50f);
            lastUpdateTime = now;
            float dtFactor = deltaMs / 16.667f;

            if (pausing) {
                if (now - pauseStartTime >= PAUSE_DURATION_MS) {
                    pausing = false;
                    targetOffset = scrollingForward ? -overflowWidth : 0f;
                }
            } else {
                float smoothFactor = 1f - (float) Math.pow(1f - SCROLL_SPEED, dtFactor);
                currentOffset = currentOffset + (targetOffset - currentOffset) * smoothFactor;

                if (Math.abs(currentOffset - targetOffset) < SNAP_THRESHOLD) {
                    currentOffset = targetOffset;
                    pausing = true;
                    pauseStartTime = now;
                    scrollingForward = !scrollingForward;
                }
            }
        }
    }

    private float getScrollOffset(String key, float overflowWidth) {
        ScrollState state = scrollStates.computeIfAbsent(key, k -> new ScrollState());
        state.update(overflowWidth);
        return state.currentOffset;
    }

    @Override
    public void render(DrawContext context) {
        if (!ConfigFetcher.getBool("potions")) return;

        Potions mod = ModuleManager.getModule(Potions.class);
        if (mc.player == null || mod == null || !mod.isEnabled()) return;

        boolean isEditing = mc.currentScreen instanceof ChatScreen;
        updateEffects(isEditing);

        boolean shouldShow = !animatedEffects.isEmpty() || isEditing;
        globalAnim = MathHelper.lerp(0.12f, globalAnim, shouldShow ? 1f : 0f);
        if (globalAnim < 0.01f) {
            wasHidden = true;
            return;
        }

        if (wasHidden && globalAnim > 0.85f) {
            scrollStates.clear();
            wasHidden = false;
        }

        updateHover();

        float s = Potions.size.getScale();
        float hoverScale = getHoverScale(0.03f);
        float hoverLift = getHoverLift(1.5f);
        float finalScale = s * hoverScale;

        float targetWidth = 108f;
        for (EffectData data : animatedEffects) {
            String name = I18n.translate(data.instance.getEffectType().value().getTranslationKey());
            if (data.instance.getAmplifier() > 0) name += " " + (data.instance.getAmplifier() + 1);
            String dur = StatusEffectUtil.getDurationText(data.instance, 1.0f, mc.world.getTickManager().getTickRate()).getString();
            float durW = fontSmall.getWidth(dur) * 0.66f;
            float pillW = durW + 7f;
            float rowWidth = 6f + 9f + 5f + fontSmall.getWidth(name) + 2f + pillW + 8f;
            targetWidth = Math.max(targetWidth, rowWidth);
        }

        stableWidth = Math.min(targetWidth, 138f);
        width = MathHelper.lerp(0.1f, width, stableWidth);
        height = MathHelper.lerp(0.1f, height, getTargetHeight());

        MatrixStack matrices = context.getMatrices();

        matrices.push();
        matrices.translate(x, y + hoverLift, 0);
        matrices.scale(finalScale, finalScale, 1f);

        int accent = Potions.useClientColor.get() ? ClientColor.getColor() : Potions.color.getColor();
        boolean useClient = Potions.useClientColor.get();
        int bgColor = HudStyle.getPanelColor(accent, useClient);
        int cardColor = HudStyle.getCardColor(accent, useClient);
        int textColor = HudStyle.getTextColor(accent, useClient);

        HudStyle.drawPanelShell(matrices, width, height, globalAnim, bgColor, cardColor, accent);

        if (fontNormal == null || fontSmall == null) {
            matrices.pop();
            return;
        }

        HudStyle.drawCenteredHeader(matrices, context, "Potions", width, globalAnim, textColor);

        // === Линия под заголовком "Potions" ===
        float headerLineY = HudStyle.CONTENT_TOP - 1.5f;
        float headerLineInset = 8f;
        Render.roundedRect(matrices, headerLineInset, headerLineY, width - headerLineInset * 2f, 0.6f, 0.3f,
                Render.reAlpha(0xFF888888, globalAnim * 0.35f));

        float minNameScale = 0.84f;
        for (EffectData data : animatedEffects) {
            String name = I18n.translate(data.instance.getEffectType().value().getTranslationKey());
            if (data.instance.getAmplifier() > 0) name += " " + (data.instance.getAmplifier() + 1);
            String dur = StatusEffectUtil.getDurationText(data.instance, 1.0f, mc.world.getTickManager().getTickRate()).getString();
            float durW = fontSmall.getWidth(dur) * 0.66f;
            float pillW = durW + 7f;
            float maxNameW = stableWidth - 6f - 9f - 5f - 8f - pillW - 2f;
            float scale = Math.min(0.88f, maxNameW / Math.max(1f, fontSmall.getWidth(name)));
            if (scale < minNameScale) minNameScale = scale;
        }

        for (EffectData data : animatedEffects) {
            renderEffectEntry(context, data, minNameScale);
        }

        matrices.pop();
    }

    private void renderEffectEntry(DrawContext context, EffectData data, float nameScale) {
        MatrixStack matrices = context.getMatrices();
        float a = data.alpha * globalAnim;
        if (a < 0.01f) return;

        String name = I18n.translate(data.instance.getEffectType().value().getTranslationKey());
        if (data.instance.getAmplifier() > 0) name += " " + (data.instance.getAmplifier() + 1);
        String dur = StatusEffectUtil.getDurationText(data.instance, 1.0f, mc.world.getTickManager().getTickRate()).getString();

        int accent = Potions.useClientColor.get() ? ClientColor.getColor() : Potions.color.getColor();
        int textColor = HudStyle.getSubTextColor(accent, Potions.useClientColor.get());
        int durColor = HudStyle.getTextColor(accent, Potions.useClientColor.get());

        boolean isLow = data.instance.getDuration() < 200;
        if (isLow) {
            float pulse = (float)(Math.sin(System.currentTimeMillis() / 300.0) * 0.5 + 0.5);
            Render.roundedRect(matrices, 5, data.visualY + 1, width - 10, 12, 3,
                    Render.reAlpha(0xFFFF4444, a * pulse * 0.12f));
        }

        try {
            Sprite sprite = mc.getStatusEffectSpriteManager().getSprite(data.instance.getEffectType());
            if (sprite != null) {
                RenderSystem.enableBlend();
                RenderSystem.setShaderColor(1f, 1f, 1f, a);
                context.drawSpriteStretched(net.minecraft.client.render.RenderLayer::getGuiTextured, sprite,
                        6, (int)(data.visualY + 2f), 9, 9);
                context.draw();
                RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            }
        } catch (Exception ignored) {}

        // === Вертикальная линия между иконкой и текстом ===
        float separatorX = 17f;
        float separatorY = data.visualY + 2.5f;
        float separatorH = 8f;
        Render.roundedRect(matrices, separatorX, separatorY, 0.6f, separatorH, 0.3f,
                Render.reAlpha(0xFF888888, a * 0.3f));

        float durScale = 0.71f;
        float durW = fontSmall.getWidth(dur) * durScale;
        float pillW = durW + 9f;
        float pillH = 9.6f;
        float pillX = width - pillW - 8f;
        float nameY = data.visualY + 1f;
        float nameTextH = fontSmall.getHeight() * nameScale;
        float timerTextH = fontSmall.getHeight() * durScale;

        float rowCenterY = nameY + (nameTextH / 2f);
        float pillY = rowCenterY - (pillH / 2f) + 1.0f;

        float nameStartX = 20f;
        float stablePillX = stableWidth - pillW - 8f;
        float stableMaxNameW = stablePillX - nameStartX - 4f;
        float nameW = fontSmall.getWidth(name) * nameScale;
        float actualMaxNameW = pillX - nameStartX - 4f;

        if (nameW > stableMaxNameW && globalAnim > 0.9f) {
            float overflowWidth = nameW - actualMaxNameW + 1.5f;
            if (overflowWidth < 0.5f) overflowWidth = 0.5f;
            float scrollOffset = getScrollOffset(name, overflowWidth);

            float s = Potions.size.getScale();
            double scaleFactor = mc.getWindow().getScaleFactor();
            int scissorX = (int)((x + nameStartX * s) * scaleFactor);
            int scissorY = (int)(mc.getWindow().getFramebufferHeight() - (y + (nameY + nameTextH) * s) * scaleFactor);
            int scissorW = (int)(Math.max(1, actualMaxNameW) * s * scaleFactor);
            int scissorH = (int)(nameTextH * s * scaleFactor);

            RenderSystem.enableScissor(scissorX, scissorY, scissorW, scissorH);
            matrices.push();
            matrices.translate(nameStartX + scrollOffset, nameY, 0);
            matrices.scale(nameScale, nameScale, 1f);
            fontSmall.draw(context, name, 0, 0, Render.reAlpha(textColor, a));
            matrices.pop();
            RenderSystem.disableScissor();
        } else {
            matrices.push();
            matrices.translate(nameStartX, nameY, 0);
            matrices.scale(nameScale, nameScale, 1f);
            fontSmall.draw(context, name, 0, 0, Render.reAlpha(textColor, a));
            matrices.pop();
        }

        // === Пилюля таймера ===
        boolean useClientColor = Potions.useClientColor.get();
        boolean lightTheme = ClientColor.isWhiteTheme();
        boolean grayTheme = ClientColor.theme.is("Серая");
        int pillColor = useClientColor
                ? (lightTheme ? 0xFF4A4651 : grayTheme ? 0xFF39424D : 0xFF403C47)
                : HudStyle.mix(accent, 0xFF000000, 0.62f);
        int pillBorder = useClientColor
                ? (lightTheme ? 0xFF3B3640 : grayTheme ? 0xFF4A5562 : 0xFF534E5B)
                : HudStyle.mix(accent, 0xFFFFFFFF, 0.22f);
        Render.roundedRect(matrices, pillX, pillY, pillW, pillH, 3.2f,
                Render.reAlpha(pillColor, a * (lightTheme ? 0.82f : grayTheme ? 0.80f : 0.72f)));
        Render.roundedRect(matrices, pillX - 0.35f, pillY - 0.35f, pillW + 0.7f, pillH + 0.7f, 3.5f,
                Render.reAlpha(pillBorder, a * (lightTheme ? 0.18f : grayTheme ? 0.24f : 0.20f)));

        String timerKey = name + "_timer";
        TimerFadeState timerState = getTimerState(timerKey, dur);

        float slideDistance = 5.5f;
        float t = timerState.transition;
        float timerBaseY = pillY + ((pillH - timerTextH) / 2f) - 0.7f;

        float charX = pillX + (pillW - durW) / 2f;
        String prev = timerState.prevText;

        for (int i = 0; i < dur.length(); i++) {
            char newChar = dur.charAt(i);
            float charW = fontSmall.getWidth(String.valueOf(newChar)) * durScale;

            boolean changed = (t < 1f) && (i >= prev.length() || prev.charAt(i) != newChar);

            if (changed) {
                float newY = timerBaseY - slideDistance * (1f - t);
                float newAlpha = t;
                matrices.push();
                matrices.translate(charX, newY, 0);
                matrices.scale(durScale, durScale, 1f);
                fontSmall.draw(context, String.valueOf(newChar), 0, 0, Render.reAlpha(durColor, a * newAlpha));
                matrices.pop();

                if (i < prev.length()) {
                    char oldChar = prev.charAt(i);
                    float oldY = timerBaseY + slideDistance * t;
                    float oldAlpha = (1f - t) * 0.5f;
                    matrices.push();
                    matrices.translate(charX, oldY, 0);
                    matrices.scale(durScale, durScale, 1f);
                    fontSmall.draw(context, String.valueOf(oldChar), 0, 0, Render.reAlpha(durColor, a * oldAlpha));
                    matrices.pop();
                }
            } else {
                matrices.push();
                matrices.translate(charX, timerBaseY, 0);
                matrices.scale(durScale, durScale, 1f);
                fontSmall.draw(context, String.valueOf(newChar), 0, 0, Render.reAlpha(durColor, a));
                matrices.pop();
            }

            charX += charW;
        }
    }

    private void updateEffects(boolean isEditing) {
        List<StatusEffectInstance> current = new ArrayList<>(mc.player.getStatusEffects());

        animatedEffects.removeIf(data -> {
            boolean active = current.stream().anyMatch(e -> e.getEffectType() == data.instance.getEffectType());
            data.alpha = MathHelper.lerp(0.12f, data.alpha, active ? 1f : 0f);
            return data.alpha < 0.01f;
        });

        for (StatusEffectInstance ei : current) {
            if (animatedEffects.stream().noneMatch(d -> d.instance.getEffectType() == ei.getEffectType())) {
                EffectData newData = new EffectData(ei, HudStyle.CONTENT_TOP);
                newData.alpha = 0f;
                animatedEffects.add(newData);
            } else {
                animatedEffects.stream()
                        .filter(d -> d.instance.getEffectType() == ei.getEffectType())
                        .forEach(d -> d.instance = ei);
            }
        }

        float currentY = HudStyle.CONTENT_TOP;
        for (EffectData data : animatedEffects) {
            data.targetY = currentY;

            if (globalAnim < 0.85f || data.alpha < 0.3f) {
                data.visualY = data.targetY;
            } else {
                data.visualY = MathHelper.lerp(0.15f, data.visualY, data.targetY);
            }

            currentY += 14f * data.alpha;
        }
    }

    private float getTargetHeight() {
        if (animatedEffects.isEmpty()) return 26f;
        float h = HudStyle.CONTENT_TOP;
        for (EffectData d : animatedEffects) h += 14f * d.alpha;
        return h + 6f;
    }

    private static class TimerFadeState {
        String lastText = "";
        String prevText = "";
        float transition = 1f;
    }

    private TimerFadeState getTimerState(String key, String currentText) {
        TimerFadeState state = timerFadeStates.computeIfAbsent(key, k -> new TimerFadeState());

        if (!state.lastText.equals(currentText)) {
            state.prevText = state.lastText;
            state.lastText = currentText;
            state.transition = 0f;
        }

        if (state.transition < 1f) {
            state.transition = MathHelper.lerp(0.07f, state.transition, 1f);
            if (state.transition > 0.97f) state.transition = 1f;
        }

        return state;
    }

    @Override public int getX() { return x; }
    @Override public int getY() { return y; }
    @Override public int getWidth() { return (int)(width * Potions.size.getScale()); }
    @Override public int getHeight() { return (int)(height * Potions.size.getScale()); }
    @Override public void setX(int x) { this.x = x; }
    @Override public void setY(int y) { this.y = y; }
    @Override public String getName() { return "Potions"; }

}