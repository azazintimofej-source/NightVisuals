package fun.nightvisuals.hud.impl;

import fun.nightvisuals.module.render.NoRender;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.hud.HudElement;
import fun.nightvisuals.hud.HudStyle;
import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.hud.Watermark;
import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.render.shader.ShaderRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;

import static fun.nightvisuals.render.font.UIFont.fontNormal;
import static fun.nightvisuals.render.font.UIFont.fontSmall;
import static fun.nightvisuals.render.font.UIFont.watermarkBrand;
import static fun.nightvisuals.render.font.UIFont.watermarkNormal;
import static fun.nightvisuals.render.font.UIFont.watermarkSmall;

public class WatermarkElement implements HudElement {
    private int x = 10, y = 10;
    private float width = 115;
    private float height = 22;
    private float appearance = 0f;
    private float currentOffsetY = 5f;
    private float visualTick = 0f;
    private long lastFrameMs = 0L;

    @Override
    public void render(DrawContext context) {
        if (!ConfigFetcher.getBool("watermark")) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        Watermark module = ModuleManager.getModule(Watermark.class);
        if (module == null) return;

        boolean enabled = module.isEnabled();
        appearance = MathHelper.lerp(0.12f, appearance, enabled ? 1f : 0f);
        if (appearance < 0.01f) return;
        updateAnimationClock();

        updateHover();

        String mode = Watermark.mode.getMode();
        if (mode.equals("Ватермарка 2")) {
            renderWatermark2(context, mc);
        } else if (mode.equals("Ватермарка 1")) {
            renderWatermark1(context, mc);
        }
    }

    private void renderWatermark1(DrawContext context, MinecraftClient mc) {
        MatrixStack matrices = context.getMatrices();

        StringBuilder statsBuilder = new StringBuilder();

        if (Watermark.elements.get("UID")) appendStat(statsBuilder, "0 UID");
        if (Watermark.elements.get("FPS")) {
            appendStat(statsBuilder, mc.fpsDebugString.split(" ")[0] + " FPS");
        }
        if (Watermark.elements.get("PING")) appendStat(statsBuilder, getPing(mc) + " MS");
        if (Watermark.elements.get("TPS")) appendStat(statsBuilder, getTps(mc) + " TPS");

        String brand = "NightVisuals";
        String statsText = statsBuilder.toString();
        float textScale = 0.85f;

        float brandWidth = wmNormal().getWidth(brand) * textScale;
        float statsWidth = wmNormal().getWidth(statsText) * textScale;

        this.width = MathHelper.lerp(0.15f, width, brandWidth + statsWidth + 28);
        this.height = 24;

        int accent = Watermark.useClientColor.get() ? ClientColor.getColor() : (Watermark.useGradient.get() ? Watermark.color1.getColor() : Watermark.singleColor.getColor());
        int secondaryAccent = Watermark.useClientColor.get() ? ClientColor.getAccentSecondaryColor() : (Watermark.useGradient.get() ? Watermark.color2.getColor() : Watermark.singleColor.getColor());
        int textColor = Watermark.useClientColor.get() ? ClientColor.getTextColor() : mix(0xFFFFFFFF, accent, 0.10f);
        float s = Watermark.size.getScale();
        float hoverScale = getHoverScale(0.024f);
        float hoverLift = getHoverLift(1.2f);
        float finalScale = s * hoverScale;
        boolean animatedDetails = Watermark.animatedDetails.get();
        float breathe = animatedDetails ? 1f + (float) Math.sin(visualTick * 2.2f) * 0.008f : 1f;

        matrices.push();
        matrices.translate(x, y + hoverLift, 0);
        matrices.scale(finalScale * breathe, finalScale * breathe, 1.0f);

        drawWatermarkBackground(matrices, 0, 0, width, height, 8.5f, appearance, accent, secondaryAccent, Watermark.useClientColor.get(), false, animatedDetails);

        float textX = 10.0f;
        float textY = (height / 2f) - (wmNormal().getHeight() * textScale / 2f);

        matrices.push();
        matrices.translate(textX, textY, 0);
        matrices.scale(textScale, textScale, 1f);
        int primaryColor = Watermark.useGradient.get()
                ? Watermark.textColor1.getColor()
                : (Watermark.useClientColor.get() ? ClientColor.getAccentColor() : Watermark.singleColor.getColor());
        int secondaryColor = Watermark.useGradient.get()
                ? Watermark.textColor2.getColor()
                : (Watermark.useClientColor.get() ? ClientColor.getAccentSecondaryColor() : Watermark.singleColor.getColor());
        drawBrandText(context, brand, 0, 0, primaryColor, secondaryColor, Watermark.animatedGradient.get(), false);
        matrices.pop();

        if (!statsText.isEmpty()) {
            matrices.push();
            matrices.translate(textX + brandWidth + 7, textY, 0);
            matrices.scale(textScale, textScale, 1f);
            drawInlineStatsText(context, statsText, 0, 0, textColor, secondaryAccent, false, 0.35f);
            matrices.pop();
        }
        matrices.pop();
    }

    private void renderWatermark2(DrawContext context, MinecraftClient mc) {
        if (mc.player == null || mc.getDebugHud().shouldShowDebugHud() || wmSmall() == null) return;

        MatrixStack matrices = context.getMatrices();

        String brand = "NightVisuals";
        String uidStr = "0 UID";
        String fpsStr = mc.fpsDebugString.split(" ")[0] + " FPS";
        String pingStr = getPing(mc) + " MS";
        String tpsStr = getTps(mc) + " TPS";
        boolean showUid = Watermark.elements.get("UID");
        boolean showFps = Watermark.elements.get("FPS");
        boolean showPing = Watermark.elements.get("PING");
        boolean showTps = Watermark.elements.get("TPS");
        int accent = Watermark.useClientColor.get() ? ClientColor.getAccentColor() : (Watermark.useGradient.get() ? Watermark.color1.getColor() : Watermark.singleColor.getColor());
        float textScale = 0.82f;
        float nameW = wmBrand().getWidth(brand) * textScale;
        float uidW = wmSmall().getWidth(uidStr) * textScale;
        float fpsW = wmSmall().getWidth(fpsStr) * textScale;
        float pingW = wmSmall().getWidth(pingStr) * textScale;
        float tpsW = wmSmall().getWidth(tpsStr) * textScale;
        float moonW = 13.0f;

        float padH = 11f;
        float pillPad = 6.2f;
        float gap = 5.5f;
        float pillH = 15.8f;
        float fontHeight = Math.max(11.0f, wmBrand().getHeight()) * textScale;

        float uidPillW = showUid ? stablePillWidth(uidW, wmSmall().getWidth("000 UID") * textScale, pillPad) : 0f;
        float fpsPillW = showFps ? stablePillWidth(fpsW, wmSmall().getWidth("000 FPS") * textScale, pillPad) : 0f;
        float pingPillW = showPing ? stablePillWidth(pingW, wmSmall().getWidth("000 MS") * textScale, pillPad) : 0f;
        float tpsPillW = showTps ? stablePillWidth(tpsW, wmSmall().getWidth("00 TPS") * textScale, pillPad) : 0f;
        int statCount = (showUid ? 1 : 0) + (showFps ? 1 : 0) + (showPing ? 1 : 0) + (showTps ? 1 : 0);
        float statsWidth = uidPillW + fpsPillW + pingPillW + tpsPillW + Math.max(0, statCount - 1) * gap;
        float bgH = 26.5f;
        float bgW = padH * 2f + nameW + (statCount > 0 ? gap + statsWidth : 0f) + gap + moonW + 4f;

        int secondaryAccent = Watermark.useClientColor.get() ? ClientColor.getAccentSecondaryColor() : (Watermark.useGradient.get() ? Watermark.color2.getColor() : mix(accent, 0xFFFFFFFF, 0.28f));
        int mainTextColor = Watermark.useClientColor.get() ? ClientColor.getTextColor() : mix(0xFFFFFFFF, accent, 0.10f);
        boolean animatedDetails = Watermark.animatedDetails.get();
        float s = Watermark.size.getScale() * 1.16f;
        float screenW = mc.getWindow().getScaledWidth() / s;
        float startX = (screenW / 2f) - (bgW / 2f);

        boolean hasBoss = false;
        try {
            NoRender noRender = ModuleManager.getModule(NoRender.class);
            boolean bossbarHidden = noRender != null && noRender.isEnabled() && NoRender.bossbar.get();

            if (!bossbarHidden) {
                java.lang.reflect.Field field = mc.inGameHud.getBossBarHud().getClass().getDeclaredField("bossBars");
                field.setAccessible(true);
                java.util.Map<?, ?> bossBars = (java.util.Map<?, ?>) field.get(mc.inGameHud.getBossBarHud());
                hasBoss = bossBars != null && !bossBars.isEmpty();
            }
        } catch (Exception ignored) {}

        float targetY = hasBoss ? (28f / s) : (5f / s);
        currentOffsetY = MathHelper.lerp(0.1f, currentOffsetY, targetY);
        float startY = currentOffsetY;

        this.x = Math.round(startX * s);
        this.y = Math.round(startY * s);
        this.width = bgW * s;
        this.height = bgH * s;

        matrices.push();
        matrices.scale(s, s, 1);

        drawWatermarkBackground(matrices, startX, startY, bgW, bgH, 10.5f, appearance, accent, secondaryAccent, Watermark.useClientColor.get(), true, animatedDetails);

        float curX = startX + padH;
        float textY = startY + (bgH - fontHeight) * 0.5f - 1.5f;
        float pillY = startY + (bgH - pillH) * 0.5f;

        matrices.push();
        matrices.translate(curX, textY, 0);
        matrices.scale(textScale, textScale, 1f);
        int primaryColor = Watermark.useGradient.get()
                ? Watermark.textColor1.getColor()
                : (Watermark.useClientColor.get() ? ClientColor.getAccentColor() : Watermark.singleColor.getColor());
        int secondaryColor = Watermark.useGradient.get()
                ? Watermark.textColor2.getColor()
                : (Watermark.useClientColor.get() ? ClientColor.getAccentSecondaryColor() : Watermark.singleColor.getColor());
        if (secondaryColor == primaryColor) secondaryColor = mix(primaryColor, 0xFFFFFFFF, 0.35f);

        drawBrandText(context, brand, 0, 0, primaryColor, secondaryColor, Watermark.animatedGradient.get(), true);
        matrices.pop();
        curX += nameW;

        curX += gap;

        if (showUid) {
            drawInfoPill(context, uidStr, curX, pillY, uidPillW, pillH, textScale, mainTextColor, secondaryAccent, accent, 0.8f, animatedDetails);
            curX += uidPillW + gap;
        }

        if (showFps) {
            drawInfoPill(context, fpsStr, curX, pillY, fpsPillW, pillH, textScale, mainTextColor, accent, secondaryAccent, 0.0f, animatedDetails);
            curX += fpsPillW + gap;
        }

        if (showPing) {
            drawInfoPill(context, pingStr, curX, pillY, pingPillW, pillH, textScale, mainTextColor, secondaryAccent, accent, 0.45f, animatedDetails);
            curX += pingPillW + gap;
        }

        if (showTps) {
            drawInfoPill(context, tpsStr, curX, pillY, tpsPillW, pillH, textScale, mainTextColor, accent, secondaryAccent, 0.25f, animatedDetails);
            curX += tpsPillW + gap;
        }

        int moonCutout = getWatermarkPanelColor(accent, Watermark.useClientColor.get());
        drawMoonIcon(matrices, curX + 0.5f, startY + (bgH - 7.2f) * 0.5f, accent, moonCutout, Watermark.moonSide.getMode(), animatedDetails);

        matrices.pop();
    }

    private void drawWatermarkBackground(MatrixStack matrices, float x, float y, float w, float h, float radius, float alpha,
                                         int accent, int secondaryAccent, boolean useClientColor, boolean compact, boolean animatedDetails) {
        matrices.push();
        matrices.translate(x, y, 0);
        int bgColor = getWatermarkPanelColor(accent, useClientColor);
        int borderColor = getWatermarkBorderColor(accent, useClientColor);
        float pulse = animatedDetails ? 0.65f + 0.35f * (float) Math.sin(visualTick * 2.1f) : 0.65f;
        boolean lightPanel = isLightColor(bgColor);
        int bgTop = Render.reAlpha(mix(bgColor, accent, lightPanel ? 0.035f : (compact ? 0.12f : 0.09f)), alpha * (lightPanel ? 0.94f : 0.91f));
        int bgBottom = Render.reAlpha(mix(bgColor, lightPanel ? 0xFFFFFFFF : 0xFF000000, lightPanel ? 0.18f : (compact ? 0.28f : 0.20f)), alpha * (lightPanel ? 0.96f : 0.97f));
        int glowColor = Render.reAlpha(mix(accent, secondaryAccent, pulse * 0.45f), alpha * (compact ? 0.20f : 0.17f));
        int border = Render.reAlpha(borderColor, alpha * 0.76f);
        int borderAccent = Render.reAlpha(mix(borderColor, accent, lightPanel ? 0.14f : 0.28f), alpha * (lightPanel ? 0.34f : 0.26f));
        int inner = Render.reAlpha(mix(secondaryAccent, lightPanel ? 0xFF000000 : 0xFFFFFFFF, lightPanel ? 0.08f : 0.22f), alpha * 0.08f);

        ShaderRenderer.drawGlow(Render.ctx(matrices), 0, 0, w, h, radius, glowColor, compact ? 8.0f : 7.0f, compact ? 0.88f : 0.72f);
        Render.roundedRect(matrices, -0.55f, -0.55f, w + 1.1f, h + 1.1f, radius + 0.55f, border);
        Render.roundedRect(matrices, -0.22f, -0.22f, w + 0.44f, h + 0.44f, radius + 0.22f, borderAccent);
        Render.roundedGradient(matrices, 0, 0, w, h, radius, bgTop, bgBottom);
        Render.roundedRect(matrices, 0.75f, 0.75f, w - 1.5f, h - 1.5f, Math.max(0f, radius - 0.75f), inner);
        if (animatedDetails) {
            drawAnimatedEdgeLines(matrices, w, h, accent, secondaryAccent, alpha, lightPanel);
        }
        matrices.pop();
    }

    private void drawInfoPill(DrawContext context, String text, float x, float y, float w, float h, float scale,
                              int textColor, int accent, int secondaryAccent, float phase, boolean animatedDetails) {
        MatrixStack matrices = context.getMatrices();
        float pulse = animatedDetails ? 0.5f + 0.5f * (float) Math.sin(visualTick * 2.4f + phase * 6.28f) : 0.45f;
        boolean lightTheme = Watermark.useClientColor.get() && ClientColor.isWhiteTheme();
        int pillBase = lightTheme ? 0xFFF3F0F8 : 0xFF05050A;
        int pillLift = lightTheme ? 0xFFFFFFFF : 0xFF15101D;
        int fillTop = Render.reAlpha(mix(pillBase, accent, lightTheme ? 0.035f : 0.16f), appearance * (lightTheme ? 0.88f : 0.36f));
        int fillBottom = Render.reAlpha(mix(pillBase, secondaryAccent, lightTheme ? 0.055f : 0.12f), appearance * (lightTheme ? 0.94f : 0.32f));
        int ringOuter = Render.reAlpha(mix(lightTheme ? 0xFFDAD4E6 : accent, lightTheme ? 0xFFFFFFFF : secondaryAccent, lightTheme ? 0.22f : 0.38f), appearance * (lightTheme ? 0.92f : 0.42f));
        int ringMiddle = Render.reAlpha(mix(lightTheme ? 0xFFFFFFFF : secondaryAccent, accent, lightTheme ? 0.10f : 0.40f + pulse * 0.10f), appearance * (lightTheme ? 0.58f : 0.30f));
        int ringInner = Render.reAlpha(lightTheme ? 0xFFFFFFFF : mix(secondaryAccent, 0xFFFFFFFF, 0.20f), appearance * (lightTheme ? 0.32f : 0.12f));

        ShaderRenderer.drawGlow(Render.ctx(matrices), x, y, w, h, h * 0.46f, Render.reAlpha(accent, appearance * (animatedDetails ? 0.06f + pulse * 0.04f : 0.05f)), 2.1f, 0.45f);
        Render.roundedRect(matrices, x - 0.85f, y - 0.85f, w + 1.7f, h + 1.7f, h * 0.54f, ringOuter);
        Render.roundedRect(matrices, x - 0.48f, y - 0.48f, w + 0.96f, h + 0.96f, h * 0.51f, ringMiddle);
        Render.roundedGradient(matrices, x, y, w, h, h * 0.47f, fillTop, fillBottom);
        Render.roundedRect(matrices, x + 0.55f, y + 0.55f, w - 1.1f, h - 1.1f, h * 0.42f, ringInner);
        Render.roundedRect(matrices, x + 1.4f, y + 1.0f, w - 2.8f, 0.65f, 0.32f,
                Render.reAlpha(pillLift, appearance * (lightTheme ? 0.48f : 0.10f)));
        if (animatedDetails) {
            float glintX = x + 2.0f + ((visualTick * 16f + phase * 21f) % Math.max(1f, w - 9f));
            Render.roundedRect(matrices, glintX, y + 2.0f, 3.0f, 0.75f, 0.35f,
                    Render.reAlpha(mix(secondaryAccent, 0xFFFFFFFF, 0.55f), appearance * 0.24f));
        }

        float textW = getPillTextWidth(text) * scale;
        float textX = x + (w - textW) * 0.5f;
        float textY = y + (h - 11f * scale) * 0.5f - 1.0f;
        MatrixStack ms = context.getMatrices();
        ms.push();
        ms.translate(textX, textY, 0);
        ms.scale(scale, scale, 1f);
        drawPillStatText(context, text, 0, 0, textColor, accent, secondaryAccent, lightTheme, animatedDetails, 0.45f + phase);
        ms.pop();
    }

    private void drawAnimatedEdgeLines(MatrixStack matrices, float w, float h, int accent, int secondaryAccent, float alpha, boolean lightPanel) {
        float lineAlpha = lightPanel ? 0.22f : 0.18f;
        int baseLeft = Render.reAlpha(mix(accent, lightPanel ? 0xFF000000 : 0xFFFFFFFF, lightPanel ? 0.12f : 0.28f), alpha * lineAlpha);
        int baseRight = Render.reAlpha(mix(secondaryAccent, lightPanel ? 0xFF000000 : 0xFFFFFFFF, lightPanel ? 0.10f : 0.20f), alpha * lineAlpha);
        int hotLeft = Render.reAlpha(mix(accent, 0xFFFFFFFF, lightPanel ? 0.08f : 0.44f), alpha * (lightPanel ? 0.32f : 0.42f));
        int hotRight = Render.reAlpha(mix(secondaryAccent, 0xFFFFFFFF, lightPanel ? 0.10f : 0.38f), alpha * (lightPanel ? 0.28f : 0.36f));

        float edgePad = Math.max(9.5f, Math.min(14.0f, w * 0.055f));
        float trackW = Math.max(1f, w - edgePad * 2f);
        float runnerW = Math.max(14f, Math.min(30f, trackW * 0.22f));

        ShaderRenderer.drawRoundedHorizontalGradient(Render.ctx(matrices), edgePad, 1.2f, trackW, 0.58f, 0.32f, baseLeft, baseRight);
        ShaderRenderer.drawRoundedHorizontalGradient(Render.ctx(matrices), edgePad, h - 1.82f, trackW, 0.58f, 0.32f, baseRight, baseLeft);
        ShaderRenderer.drawRoundedHorizontalGradient(Render.ctx(matrices), edgePad + 1.8f, 2.65f, trackW - 3.6f, 0.34f, 0.18f,
                Render.reAlpha(baseLeft, alpha * 0.08f), Render.reAlpha(baseRight, alpha * 0.10f));
        ShaderRenderer.drawRoundedHorizontalGradient(Render.ctx(matrices), edgePad + 1.8f, h - 3.22f, trackW - 3.6f, 0.34f, 0.18f,
                Render.reAlpha(baseRight, alpha * 0.08f), Render.reAlpha(baseLeft, alpha * 0.10f));

        drawEdgeRunner(matrices, edgePad, 1.00f, trackW, runnerW, visualTick * 17.0f, accent, secondaryAccent, hotLeft);
        drawEdgeRunner(matrices, edgePad, 1.92f, trackW, runnerW * 0.72f, visualTick * 13.5f + trackW * 0.46f, secondaryAccent, accent, hotRight);
        drawEdgeRunner(matrices, edgePad, h - 2.12f, trackW, runnerW, visualTick * 14.5f + trackW * 0.28f, secondaryAccent, accent, hotRight);
        drawEdgeRunner(matrices, edgePad, h - 3.04f, trackW, runnerW * 0.68f, visualTick * 11.2f + trackW * 0.72f, accent, secondaryAccent, hotLeft);

        float sideTrack = Math.max(1f, h - 13.0f);
        float leftY = 6.0f + positiveModulo(visualTick * 5.8f, sideTrack);
        float rightY = 6.0f + positiveModulo(visualTick * 4.9f + sideTrack * 0.55f, sideTrack);
        Render.roundedRect(matrices, 1.10f, leftY, 0.72f, 4.7f, 0.36f, Render.reAlpha(hotLeft, alpha * (lightPanel ? 0.18f : 0.24f)));
        Render.roundedRect(matrices, w - 1.82f, rightY, 0.72f, 4.7f, 0.36f, Render.reAlpha(hotRight, alpha * (lightPanel ? 0.16f : 0.22f)));
    }

    private void drawEdgeRunner(MatrixStack matrices, float trackX, float y, float trackW, float runnerW,
                                float distance, int startAccent, int endAccent, int hotColor) {
        runnerW = Math.max(4f, Math.min(runnerW, trackW));
        float travel = Math.max(1f, trackW - runnerW);
        float x = trackX + positiveModulo(distance, travel);
        float half = runnerW * 0.5f;

        ShaderRenderer.drawRoundedHorizontalGradient(Render.ctx(matrices), x, y, half, 0.92f, 0.48f,
                Render.reAlpha(startAccent, 0f), hotColor);
        ShaderRenderer.drawRoundedHorizontalGradient(Render.ctx(matrices), x + half, y, half, 0.92f, 0.48f,
                hotColor, Render.reAlpha(endAccent, 0f));
    }

    private void appendStat(StringBuilder builder, String value) {
        if (builder.length() > 0) builder.append("  ");
        builder.append(value);
    }

    private float stablePillWidth(float currentTextWidth, float stableTextWidth, float pad) {
        return Math.max(currentTextWidth, stableTextWidth) + pad * 2f;
    }

    private float positiveModulo(float value, float modulo) {
        if (modulo <= 0f) return 0f;
        float result = value % modulo;
        return result < 0f ? result + modulo : result;
    }

    private void updateAnimationClock() {
        long now = System.currentTimeMillis();
        if (lastFrameMs == 0L) {
            lastFrameMs = now;
            return;
        }

        float delta = MathHelper.clamp((now - lastFrameMs) / 1000f, 0f, 0.05f);
        lastFrameMs = now;
        visualTick = (visualTick + delta) % 100000f;
    }

    private int getWatermarkPanelColor(int accent, boolean useClientColor) {
        if (useClientColor && ClientColor.isWhiteTheme()) {
            return 0xFFF0EDF5;
        }
        if (useClientColor) {
            return mix(ClientColor.getPanelColor(), 0xFF000000, 0.18f);
        }
        return mix(accent, 0xFF000000, 0.84f);
    }

    private int getWatermarkBorderColor(int accent, boolean useClientColor) {
        if (useClientColor && ClientColor.isWhiteTheme()) {
            return 0xFFD8D2E2;
        }
        if (useClientColor) {
            return mix(ClientColor.getBorderColor(), accent, 0.16f);
        }
        return mix(accent, 0xFFFFFFFF, 0.16f);
    }

    private boolean isLightColor(int color) {
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        return (r * 299 + g * 587 + b * 114) > 160000;
    }

    private void drawMoonIcon(MatrixStack matrices, float x, float y, int moonColor, int cutoutColor, String side, boolean animatedDetails) {
        float size = 7.2f;
        float radius = size / 2f;
        float sway = animatedDetails ? (float) Math.sin(visualTick * 1.05f) * 0.16f : 0f;
        float bob = animatedDetails ? (0.5f + 0.5f * (float) Math.sin(visualTick * 1.18f - 0.45f)) * 0.34f : 0f;
        float pulse = animatedDetails ? 0.82f + 0.18f * (float) Math.sin(visualTick * 1.35f + 0.7f) : 0.88f;
        x += sway;
        y += bob;
        int ring = Render.reAlpha(mix(moonColor, 0xFFFFFFFF, 0.18f), appearance * (0.18f + pulse * 0.06f));
        int fill = Render.reAlpha(mix(moonColor, 0xFFFFFFFF, 0.24f), appearance);
        int cutout = Render.reAlpha(cutoutColor, appearance);

        Render.roundedRect(matrices, x - 0.45f, y - 0.45f, size + 0.9f, size + 0.9f, radius + 0.45f, ring);
        Render.roundedRect(matrices, x, y, size, size, radius, fill);
        Render.roundedRect(matrices, x + size * 0.64f, y + size * 0.18f, 1.05f, 1.05f, 0.52f, Render.reAlpha(0xFFFFFFFF, appearance * (0.20f + pulse * 0.16f)));
        float cutoutX = side.equals("Справа") ? x - 1.55f : x + 1.55f;
        cutoutX = cutoutX < x ? x - 1.20f : x + 1.20f;
        Render.roundedRect(matrices, cutoutX, y + 0.10f, size - 0.20f, size - 0.20f, radius, cutout);
    }

    private void drawBrandText(DrawContext context, String text, float x, float y,
                               int primaryColor, int secondaryColor, boolean animated, boolean small) {
        int shadow = getTextShadowColor(primaryColor);
        int shine = Render.reAlpha(mix(secondaryColor, 0xFFFFFFFF, ClientColor.isWhiteTheme() ? 0.18f : 0.48f), appearance * 0.20f);

        if (small) {
            wmBrand().draw(context, text, x + 0.45f, y + 0.55f, Render.reAlpha(shadow, appearance * 0.46f));
            drawGradientString(context, text, x, y, appearance, primaryColor, secondaryColor, animated, wmBrand(), 0.05f);
            wmBrand().draw(context, text, x, y - 0.35f, shine);
        } else {
            wmNormal().draw(context, text, x + 0.45f, y + 0.55f, Render.reAlpha(shadow, appearance * 0.40f));
            drawGradientString(context, text, x, y, appearance, primaryColor, secondaryColor, animated, false, 0.05f);
            wmNormal().draw(context, text, x, y - 0.35f, shine);
        }
    }

    private void drawInlineStatsText(DrawContext context, String text, float x, float y,
                                     int textColor, int accent, boolean small, float phase) {
        int shadow = getTextShadowColor(textColor);
        int endColor = mix(textColor, accent, ClientColor.isWhiteTheme() ? 0.16f : 0.30f);

        if (small) {
            wmSmall().draw(context, text, x + 0.35f, y + 0.45f, Render.reAlpha(shadow, appearance * 0.30f));
        } else {
            wmNormal().draw(context, text, x + 0.35f, y + 0.45f, Render.reAlpha(shadow, appearance * 0.30f));
        }
        drawGradientString(context, text, x, y, appearance * 0.92f, textColor, endColor,
                Watermark.animatedGradient.get() && Watermark.animatedDetails.get(), small, phase);
    }

    private void drawPillStatText(DrawContext context, String text, float x, float y,
                                  int textColor, int accent, int secondaryAccent,
                                  boolean lightTheme, boolean animated, float phase) {
        String value = text;
        String label = "";
        int split = text.indexOf(' ');
        if (split > 0 && split + 1 < text.length()) {
            value = text.substring(0, split);
            label = text.substring(split + 1);
        }
        label = label.toUpperCase();

        int valueEnd = mix(textColor, accent, lightTheme ? 0.16f : 0.36f);
        int labelColor = mix(textColor, secondaryAccent, lightTheme ? 0.28f : 0.48f);
        int shadow = getTextShadowColor(textColor);

        wmSmall().draw(context, value, x + 0.35f, y + 0.45f, Render.reAlpha(shadow, appearance * 0.26f));
        drawGradientString(context, value, x, y, appearance, textColor, valueEnd, animated, true, phase);

        if (!label.isEmpty()) {
            float gap = 2.2f;
            float labelScale = 0.82f;
            float labelX = x + wmSmall().getWidth(value) + gap;
            MatrixStack matrices = context.getMatrices();
            matrices.push();
            matrices.translate(labelX, y + 0.65f, 0);
            matrices.scale(labelScale, labelScale, 1f);
            wmSmall().draw(context, label, 0.25f, 0.35f, Render.reAlpha(shadow, appearance * 0.20f));
            drawGradientString(context, label, 0, 0, appearance * 0.78f, labelColor,
                    mix(labelColor, secondaryAccent, lightTheme ? 0.12f : 0.28f), animated, true, phase + 0.22f);
            matrices.pop();
        }
    }

    private float getPillTextWidth(String text) {
        int split = text.indexOf(' ');
        if (split <= 0 || split + 1 >= text.length()) {
            return wmSmall().getWidth(text);
        }
        String value = text.substring(0, split);
        String label = text.substring(split + 1);
        return wmSmall().getWidth(value) + 2.2f + wmSmall().getWidth(label) * 0.82f;
    }

    private int getTextShadowColor(int color) {
        return ClientColor.isWhiteTheme() ? mix(color, 0xFF000000, 0.42f) : 0xFF05020A;
    }

    private fun.nightvisuals.render.font.UIFont wmNormal() {
        return watermarkNormal != null ? watermarkNormal : fontNormal;
    }

    private fun.nightvisuals.render.font.UIFont wmSmall() {
        return watermarkSmall != null ? watermarkSmall : fontSmall;
    }

    private fun.nightvisuals.render.font.UIFont wmBrand() {
        return watermarkBrand != null ? watermarkBrand : wmSmall();
    }

    private void drawGradientString(DrawContext context, String text, float x, float y,
                                    float alpha, int startColor, int endColor,
                                    boolean animated, boolean small) {
        drawGradientString(context, text, x, y, alpha, startColor, endColor, animated, small, 0f);
    }

    private void drawGradientString(DrawContext context, String text, float x, float y,
                                    float alpha, int startColor, int endColor,
                                    boolean animated, boolean small, float phase) {
        drawGradientString(context, text, x, y, alpha, startColor, endColor, animated,
                small ? wmSmall() : wmNormal(), phase);
    }

    private void drawGradientString(DrawContext context, String text, float x, float y,
                                    float alpha, int startColor, int endColor,
                                    boolean animated, fun.nightvisuals.render.font.UIFont font, float phase) {
        float posX = x;
        int len = text.length();
        float timeFactor = animated ? (visualTick * 0.42f + phase) % 1.0f : phase % 1.0f;

        for (int i = 0; i < len; i++) {
            String ch = String.valueOf(text.charAt(i));
            float ratio = len > 1 ? (float) i / (len - 1) : 0f;

            float t = (ratio + timeFactor) % 1.0f;
            t = t < 0.5f ? t * 2f : (1f - t) * 2f;

            int r1 = (startColor >> 16) & 0xFF, g1 = (startColor >> 8) & 0xFF, b1 = startColor & 0xFF;
            int r2 = (endColor >> 16) & 0xFF,   g2 = (endColor >> 8) & 0xFF,   b2 = endColor & 0xFF;
            int r  = (int)(r1 + (r2 - r1) * t);
            int g  = (int)(g1 + (g2 - g1) * t);
            int b  = (int)(b1 + (b2 - b1) * t);
            int color = Render.reAlpha(0xFF000000 | (r << 16) | (g << 8) | b, alpha);

            font.draw(context, ch, posX, y, color);
            posX += font.getWidth(ch);
        }
    }

    private int getPing(MinecraftClient mc) {
        if (mc.getNetworkHandler() != null) {
            PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            if (entry != null) return entry.getLatency();
        }
        return 0;
    }

    private int getTps(MinecraftClient mc) {
        if (mc.world == null) return 20;
        return Math.round(MathHelper.clamp(mc.world.getTickManager().getTickRate(), 0f, 20f));
    }

    @Override public int getX() { return x; }
    @Override public int getY() { return y; }
    @Override public int getWidth() { return (int)(width * Watermark.size.getScale()); }
    @Override public int getHeight() { return (int)(height * Watermark.size.getScale()); }
    @Override public void setX(int x) { this.x = x; }
    @Override public void setY(int y) { this.y = y; }
    @Override public String getName() { return "Watermark"; }

    private int mix(int base, int accent, float factor) {
        factor = Math.max(0f, Math.min(1f, factor));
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
