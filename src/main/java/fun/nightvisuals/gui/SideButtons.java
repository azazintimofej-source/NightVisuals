package fun.nightvisuals.gui;

import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.animation.AnimationUtils;
import fun.nightvisuals.render.color.ColorUtils;
import fun.nightvisuals.render.core.NVRenderSystem;
import fun.nightvisuals.render.core.RenderContext;
import fun.nightvisuals.render.effects.GlowRenderer;
import fun.nightvisuals.render.effects.ShadowRenderer;
import fun.nightvisuals.render.shader.ShaderRenderer;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

public class SideButtons {
    private static final float BTN_H = 26f;   // was 24
    private static final float BTN_W = 30f;   // was 28
    private static final float BTN_GAP = 7f;  // was 6
    private static final float BTN_BLOCK_H = BTN_H * 3 + BTN_GAP * 2;
    private static final float BTN_RADIUS = 10f;  // was 6 -> loader style bigger radius

    private static final Identifier KEYBOARD_ICON = Identifier.of("nightvisuals", "textures/gui/keyboard.png");

    private final AnimationUtils.Spring[] hoverAnims = {
            AnimationUtils.Spring.smooth(),
            AnimationUtils.Spring.smooth(),
            AnimationUtils.Spring.smooth()
    };

    public CsGUI.ActiveView handleClick(double mx, double my, float bx, float by, float panelH) {
        for (int idx = 0; idx < 3; idx++) {
            float btnY = getBtnY(by, panelH, idx);
            if (isInside(mx, my, bx, btnY, BTN_W, BTN_H)) {
                return CsGUI.ActiveView.values()[idx + 1];
            }
        }
        return null;
    }

    public void render(RenderContext ctx, MatrixStack matrices, float bx, float by, float panelH,
                       int mx, int my, float alpha, float t, int accent, CsGUI.ActiveView activeView) {
        for (int i = 0; i < 3; i++) {
            CsGUI.ActiveView view = CsGUI.ActiveView.values()[i + 1];
            boolean active = activeView == view;
            drawBtn(ctx, matrices, bx, getBtnY(by, panelH, i), mx, my, accent, alpha, t, i, active);
        }
    }

    private void drawBtn(RenderContext ctx, MatrixStack matrices, float bx, float by,
                         int mx, int my, int accent, float alpha, float t, int idx, boolean active) {
        boolean hov = isInside(mx, my, bx, by, BTN_W, BTN_H);
        boolean lit = hov || active;

        hoverAnims[idx].setTarget(lit ? 1f : 0f);
        hoverAnims[idx].update();
        float hoverVal = hoverAnims[idx].getSmoothValue();

        int a = (int) (alpha * 255f);

        // ===== LOADER STYLE: deeper shadow =====
        ShadowRenderer.draw(ctx, bx - 1f, by - 0.5f, BTN_W + 2f, BTN_H + 2f, BTN_RADIUS + 2f,
                ColorUtils.withAlpha(0xFF000000, (int) (alpha * (60f + hoverVal * 40f))), 2, 1.5f);

        // ===== BACKGROUND =====
        int bgColor = ColorUtils.lerp(ClientColor.getPanelColor(), ClientColor.getCardHoverColor(), hoverVal);
        ShaderRenderer.drawRounded(ctx, bx, by, BTN_W, BTN_H, BTN_RADIUS,
                ColorUtils.withAlpha(bgColor, a));

        // ===== LOADER STYLE: border (always visible, accent on hover/active) =====
        int borderColor = ColorUtils.lerp(
                ClientColor.getBorderColor(),
                accent,
                hoverVal * 0.5f
        );
        ShaderRenderer.drawRoundedWithBorder(ctx, bx, by, BTN_W, BTN_H, BTN_RADIUS,
                ColorUtils.TRANSPARENT, 0.7f,
                ColorUtils.withAlpha(borderColor, (int) (a * (0.35f + hoverVal * 0.35f))));

        // ===== LOADER STYLE: glow on active =====
        if (lit) {
            GlowRenderer.drawSoft(ctx, bx - 2f, by - 2f, BTN_W + 4f, BTN_H + 4f, BTN_RADIUS + 2f,
                    ColorUtils.withAlpha(accent, (int) (a * hoverVal * 0.12f)), 5f);
        }

        // Accent indicator removed — avoid drawing a persistent left line

        int ic = lit ? accent : ClientColor.getSubTextColor();
        float cx = bx + BTN_W / 2f;
        float cy = by + BTN_H / 2f;

        switch (idx) {
            case 0 -> drawConfigIcon(ctx, bx, by, ic, a);
            case 1 -> drawFriendsIcon(ctx, matrices, bx, by, cx, cy, ic, a);
            case 2 -> drawBindsIcon(ctx, matrices, bx, by, cx, cy, ic, a);
        }
    }

    private void drawConfigIcon(RenderContext ctx, float bx, float by, int color, int a) {
        float ix = bx + 8f;
        float iy = by + 7f;
        float docW = BTN_W - 16f;
        float docH = BTN_H - 14f;
        int c = ColorUtils.withAlpha(color, a);

        Render.roundedRect(ctx, ix, iy, docW, docH, 2.5f, c);
        Render.roundedRect(ctx, ix + docW - 4f, iy, 4f, 4f, 1f,
                ColorUtils.withAlpha(ColorUtils.darken(color, 0.3f), a));
        int lineColor = ColorUtils.withAlpha(ColorUtils.darken(color, 0.4f), (int) (a * 0.7f));
        Render.rect(ctx, ix + 2f, iy + 5f, docW - 6f, 1f, lineColor);
        Render.rect(ctx, ix + 2f, iy + 7.5f, docW - 8f, 1f, lineColor);
    }

    private void drawFriendsIcon(RenderContext ctx, MatrixStack matrices, float bx, float by,
                                 float cx, float cy, int color, int a) {
        int c = ColorUtils.withAlpha(color, a);
        float headSize = 6f;
        float headX = cx - headSize / 2f;
        float headY = cy - 6f;
        Render.roundedRect(ctx, headX, headY, headSize, headSize, 1.5f, c);
        Render.roundedRect(ctx, cx - 5f, cy + 1.5f, 10f, 4.5f, 2f, c);
    }

    private void drawBindsIcon(RenderContext ctx, MatrixStack matrices, float bx, float by,
                               float cx, float cy, int color, int a) {
        float iconSize = 12f;
        float iconX = cx - iconSize / 2f;
        float iconY = cy - iconSize / 2f;

        int tintedColor = ColorUtils.withAlpha(color, a);
        float r = ((tintedColor >> 16) & 0xFF) / 255f;
        float g = ((tintedColor >> 8) & 0xFF) / 255f;
        float b = (tintedColor & 0xFF) / 255f;
        float al = ((tintedColor >> 24) & 0xFF) / 255f;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(r, g, b, al);
        RenderSystem.setShaderTexture(0, KEYBOARD_ICON);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX);

        Matrix4f matrix = matrices.peek().getPositionMatrix();
        BufferBuilder buf = Tessellator.getInstance()
                .begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
        buf.vertex(matrix, iconX, iconY + iconSize, 0).texture(0f, 1f);
        buf.vertex(matrix, iconX + iconSize, iconY + iconSize, 0).texture(1f, 1f);
        buf.vertex(matrix, iconX + iconSize, iconY, 0).texture(1f, 0f);
        buf.vertex(matrix, iconX, iconY, 0).texture(0f, 0f);
        BufferRenderer.drawWithGlobalProgram(buf.end());

        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }

    private float getBtnY(float baseY, float panelH, int index) {
        return baseY + (panelH / 2f) - (BTN_BLOCK_H / 2f) + index * (BTN_H + BTN_GAP);
    }

    private boolean isInside(double mx, double my, float rx, float ry, float w, float h) {
        return mx >= rx && mx <= rx + w && my >= ry && my <= ry + h;
    }
}
