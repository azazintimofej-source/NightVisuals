package fun.nightvisuals.hud.impl;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.hud.HudElement;
import fun.nightvisuals.hud.HudIcons;
import fun.nightvisuals.hud.HudStyle;
import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.hud.CooldownsHUD;
import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.utils.CooldownUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static fun.nightvisuals.render.font.UIFont.fontNormal;
import static fun.nightvisuals.render.font.UIFont.fontSmall;

public class CooldownsHUDElement implements HudElement {
    private final MinecraftClient mc = MinecraftClient.getInstance();
    private int x = 10, y = 210;
    private float animHeight = 28f;
    private float appearance = 0f;
    private final float width = 128f;

    private final Map<String, ScrollState> scrollStates = new HashMap<>();

    @Override
    public void render(DrawContext context) {
        if (!ConfigFetcher.getBool("cooldowns")) return;

        CooldownsHUD mod = ModuleManager.getModule(CooldownsHUD.class);
        if (mod == null || !mod.isEnabled() || mc.player == null) return;

        boolean isEditing = mc.currentScreen instanceof ChatScreen;
        List<CooldownUtils.CooldownEntry> cooldowns = CooldownUtils.getActiveCooldowns(mc);

        appearance = MathHelper.lerp(0.12f, appearance, (cooldowns.isEmpty() && !isEditing) ? 0f : 1f);
        if (appearance < 0.01f) return;

        float headerHeight = HudStyle.HEADER_HEIGHT;
        float rowHeight = 18f;
        float targetHeight = headerHeight + (cooldowns.size() * rowHeight) + (cooldowns.isEmpty() ? 0f : 5f);
        animHeight = MathHelper.lerp(0.14f, animHeight, targetHeight);

        updateHover();

        float scale = CooldownsHUD.size.getScale();
        float hoverScale = getHoverScale(0.03f);
        float hoverLift = getHoverLift(1.5f);
        float finalScale = scale * hoverScale;

        int accent = CooldownsHUD.useClientColor.get() ? ClientColor.getColor() : CooldownsHUD.color.getColor();
        boolean useClient = CooldownsHUD.useClientColor.get();
        int bgColor = HudStyle.getPanelColor(accent, useClient);
        int cardColor = HudStyle.getCardColor(accent, useClient);
        int textColor = HudStyle.getTextColor(accent, useClient);

        MatrixStack matrices = context.getMatrices();

        matrices.push();
        matrices.translate(x, y + hoverLift, 300);
        matrices.scale(finalScale, finalScale, 1f);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        HudStyle.drawPanelShell(matrices, width, animHeight, appearance, bgColor, cardColor, accent);

        if (fontNormal == null || fontSmall == null) {
            matrices.pop();
            return;
        }

        HudStyle.drawHeaderWithIconLeft(matrices, context, "Cooldowns", HudIcons.Type.CLOCK, width, appearance, accent, textColor, -1.5f);
        matrices.pop();

        float py = headerHeight;
        for (CooldownUtils.CooldownEntry entry : cooldowns) {
            float rowAlpha = MathHelper.clamp((animHeight - py) / rowHeight, 0f, 1f) * appearance;
            if (rowAlpha > 0.01f) {
                drawCooldownRow(context, entry, py, rowAlpha, accent, finalScale);
            }
            py += rowHeight;
        }
    }

    private void drawCooldownRow(DrawContext context, CooldownUtils.CooldownEntry entry, float py, float alpha, int accent, float scale) {
        int textColor = HudStyle.getSubTextColor(accent, CooldownsHUD.useClientColor.get());
        String name = entry.getStack().getName().getString();
        String time = CooldownUtils.formatSeconds(entry.getSecondsLeft()) + "s";

        float nameScale = 0.75f;
        float timeScale = 0.75f;
        float timeW = fontSmall.getWidth(time) * timeScale;
        float gap = 4f;
        float maxNameW = width - timeW - 28f - gap - 10f;
        float nameW = fontSmall.getWidth(name) * nameScale;

        MatrixStack matrices = context.getMatrices();

        matrices.push();
        matrices.translate(x, y, 300);
        matrices.scale(scale, scale, 1f);
        DiffuseLighting.enableGuiDepthLighting();
        context.drawItem(entry.getStack(), 8, (int) py + 1);
        DiffuseLighting.disableGuiDepthLighting();
        context.draw();
        matrices.pop();

        matrices.push();
        matrices.translate(x, y, 0);
        matrices.scale(scale, scale, 1f);

        if (nameW > maxNameW) {
            float overflowWidth = nameW - maxNameW;
            float scrollOffset = getScrollOffset(name, overflowWidth);

            double scaleFactor = mc.getWindow().getScaleFactor();
            int scissorX = (int)((x + 28 * scale) * scaleFactor);
            int scissorY = (int)(mc.getWindow().getFramebufferHeight() - (y + (py + 14) * scale) * scaleFactor);
            int scissorW = (int)(maxNameW * scale * scaleFactor);
            int scissorH = (int)(14 * scale * scaleFactor);

            RenderSystem.enableScissor(scissorX, scissorY, scissorW, scissorH);

            matrices.push();
            matrices.translate(28 + scrollOffset, py + 3, 0);
            matrices.scale(nameScale, nameScale, 1f);
            fontSmall.draw(context, name, 0, 0, Render.reAlpha(textColor, alpha));
            matrices.pop();

            RenderSystem.disableScissor();
        } else {
            matrices.push();
            matrices.translate(28, py + 3, 0);
            matrices.scale(nameScale, nameScale, 1f);
            fontSmall.draw(context, name, 0, 0, Render.reAlpha(textColor, alpha));
            matrices.pop();
        }

        matrices.push();
        matrices.translate(width - timeW - 10, py + 3, 0);
        matrices.scale(timeScale, timeScale, 1f);
        fontSmall.draw(context, time, 0, 0, Render.reAlpha(accent, alpha));
        matrices.pop();

        matrices.pop();
    }

    private float getScrollOffset(String key, float overflowWidth) {
        ScrollState state = scrollStates.computeIfAbsent(key, k -> new ScrollState());
        state.update(overflowWidth);
        return state.currentOffset;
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

    @Override public int getX() { return x; }
    @Override public int getY() { return y; }
    @Override public void setX(int x) { this.x = x; }
    @Override public void setY(int y) { this.y = y; }
    @Override public String getName() { return "CooldownsHUD"; }
    @Override public int getWidth() { return (int)(width * CooldownsHUD.size.getScale()); }
    @Override public int getHeight() { return (int)(animHeight * CooldownsHUD.size.getScale()); }

}