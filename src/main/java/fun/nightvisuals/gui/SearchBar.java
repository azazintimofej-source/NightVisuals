package fun.nightvisuals.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.gui.utils.GuiStyle;
import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.animation.AnimationUtils;
import fun.nightvisuals.render.color.ColorUtils;
import fun.nightvisuals.render.core.RenderContext;
import fun.nightvisuals.render.effects.GlowRenderer;
import fun.nightvisuals.render.effects.ShadowRenderer;
import fun.nightvisuals.render.font.UIFont;
import fun.nightvisuals.render.shader.ShaderRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

public class SearchBar {

    private static final Identifier SEARCH_ICON = Identifier.of("nightvisuals", "textures/gui/search.png");

    private String query = "";
    private boolean focused = false;
    private final AnimationUtils.Spring focusAnim = AnimationUtils.Spring.smooth();
    private final AnimationUtils.Spring cursorAnim = AnimationUtils.Spring.smooth();

    private float renderX, renderY, renderW, renderH;

    private boolean backspaceHeld = false;
    private long backspaceHeldSince = 0;
    private long lastBackspaceRepeat = 0;
    private int backspaceRepeatCount = 0;
    private static final long BACKSPACE_INITIAL_DELAY = 350;

    public void render(DrawContext context, int x, int y, int w, int h, float alpha) {
        this.renderX = x;
        this.renderY = y;
        this.renderW = w;
        this.renderH = h;

        processBackspaceRepeat();

        focusAnim.setTarget(focused ? 1f : 0f);
        focusAnim.update();
        float focus = focusAnim.getSmoothValue();

        MatrixStack matrices = context.getMatrices();
        RenderContext ctx = Render.ctx(context);
        int a = (int) (alpha * 255f);
        // ===== LOADER STYLE: radius 9 (like InputField CornerRadius=9) =====
        float radius = 7f;

        // ===== LOADER STYLE: shadow on focus =====
        if (focus > 0.01f) {
            ShadowRenderer.draw(ctx, x - 1f, y - 0.5f, w + 2f, h + 2f, radius + 1f,
                    ColorUtils.withAlpha(ClientColor.getModernElevationColor(), (int) (focus * alpha * 60f)), 2, 1f);
        }

        // ===== BACKGROUND =====
        ShaderRenderer.drawRounded(ctx, x, y, w, h, radius,
                ColorUtils.withAlpha(ClientColor.getCardColor(), a));

        // ===== LOADER STYLE: border (always visible, brighter on focus) =====
        int borderColor = ColorUtils.lerp(
                ClientColor.getBorderColor(),
                GuiStyle.accent(),
                focus * 0.5f
        );
        ShaderRenderer.drawRoundedWithBorder(ctx, x, y, w, h, radius, ColorUtils.TRANSPARENT, 0.6f,
                ColorUtils.withAlpha(borderColor, (int) (a * (0.35f + focus * 0.4f))));

        // ===== LOADER STYLE: glow on focus (like InputGlow in Styles.xaml) =====
        if (focus > 0.01f) {
            GlowRenderer.drawSoft(ctx, x - 1f, y - 1f, w + 2f, h + 2f, radius + 1f,
                    ColorUtils.withAlpha(GuiStyle.accent(), (int) (focus * alpha * 35f)), 4f);

            // Accent line at bottom (like loader focused input)
            float lineW = (w - 8f) * focus;
            float lineX = x + (w - lineW) / 2f;
            Render.roundedRect(ctx, lineX, y + h - 1.5f, lineW, 1.2f, 0.6f,
                    ColorUtils.withAlpha(GuiStyle.accent(), (int) (alpha * focus * 200f)));
        }

        float textX = x + 6f;
        float textY = y + h / 2f - 5f;
        float scale = 0.55f;

        if (query.isEmpty() && !focused) {
            float iconSize = 12f;
            float iconX = x + 4f;
            float iconY = y + (h - iconSize) / 2f;
            float iconAlpha = alpha * 0.45f;

            int subText = ClientColor.getSubTextColor();
            float ir = ((subText >> 16) & 0xFF) / 255f;
            float ig = ((subText >> 8) & 0xFF) / 255f;
            float ib = (subText & 0xFF) / 255f;

            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(ir, ig, ib, iconAlpha);
            RenderSystem.setShaderTexture(0, SEARCH_ICON);
            RenderSystem.setShader(net.minecraft.client.gl.ShaderProgramKeys.POSITION_TEX);

            org.joml.Matrix4f matrix = matrices.peek().getPositionMatrix();
            BufferBuilder buf = net.minecraft.client.render.Tessellator.getInstance()
                    .begin(net.minecraft.client.render.VertexFormat.DrawMode.QUADS, net.minecraft.client.render.VertexFormats.POSITION_TEXTURE);
            buf.vertex(matrix, iconX, iconY + iconSize, 0).texture(0f, 1f);
            buf.vertex(matrix, iconX + iconSize, iconY + iconSize, 0).texture(1f, 1f);
            buf.vertex(matrix, iconX + iconSize, iconY, 0).texture(1f, 0f);
            buf.vertex(matrix, iconX, iconY, 0).texture(0f, 0f);
            net.minecraft.client.render.BufferRenderer.drawWithGlobalProgram(buf.end());

            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);

            float placeholderX = iconX + iconSize + 3f;
            matrices.push();
            matrices.translate(placeholderX, textY, 0);
            matrices.scale(scale, scale, 1f);
            UIFont.fontSmall.draw(context, "Search...", 0, 0,
                    ColorUtils.withAlpha(ClientColor.getSubTextColor(), (int) (a * 0.5f)));
            matrices.pop();
        } else {
            matrices.push();
            matrices.translate(textX, textY, 0);
            matrices.scale(scale, scale, 1f);
            UIFont.fontSmall.draw(context, query, 0, 0,
                    ColorUtils.withAlpha(ClientColor.getTextColor(), a));
            matrices.pop();
        }

        // ===== LOADER STYLE: cursor with accent color =====
        if (focused) {
            float cursorX = textX + UIFont.fontSmall.getWidth(query) * scale + 1f;
            float time = System.currentTimeMillis() / 1000f;
            float blink;
            if (ClientColor.isNeon()) {
                blink = 0.5f + 0.5f * (float) Math.sin(time * 4f);
            } else {
                blink = ((int) (time * 2f) % 2 == 0) ? 1f : 0f;
            }
            Render.rect(ctx, cursorX, y + 2.5f, 0.8f, h - 5f,
                    ColorUtils.withAlpha(GuiStyle.accent(), (int) (alpha * blink * 200f)));
        }
    }

    private void processBackspaceRepeat() {
        if (!focused || !backspaceHeld || query.isEmpty()) {
            if (query.isEmpty()) backspaceHeld = false;
            return;
        }

        long now = System.currentTimeMillis();
        long held = now - backspaceHeldSince;

        if (held < BACKSPACE_INITIAL_DELAY) return;

        long delay;
        if (backspaceRepeatCount < 5) delay = 55;
        else if (backspaceRepeatCount < 15) delay = 35;
        else if (backspaceRepeatCount < 30) delay = 20;
        else delay = 12;

        if (now - lastBackspaceRepeat >= delay) {
            query = query.substring(0, query.length() - 1);
            lastBackspaceRepeat = now;
            backspaceRepeatCount++;
        }
    }

    public boolean mouseClicked(double mx, double my, int button) {
        boolean inside = mx >= renderX && mx <= renderX + renderW && my >= renderY && my <= renderY + renderH;
        if (inside) {
            focused = true;
            return true;
        }
        return false;
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!focused) return false;
        if (keyCode == 259) {
            if (!backspaceHeld) {
                if (!query.isEmpty()) {
                    query = query.substring(0, query.length() - 1);
                }
                backspaceHeld = true;
                backspaceHeldSince = System.currentTimeMillis();
                lastBackspaceRepeat = System.currentTimeMillis();
                backspaceRepeatCount = 0;
            }
            return true;
        }
        if (keyCode == 256) {
            focused = false;
            backspaceHeld = false;
            return true;
        }
        return false;
    }

    public boolean keyReleased(int keyCode) {
        if (keyCode == 259) {
            backspaceHeld = false;
            backspaceRepeatCount = 0;
        }
        return focused;
    }

    public boolean charTyped(char chr, int modifiers) {
        if (!focused) return false;
        if (query.length() < 24 && chr >= 32) {
            query += chr;
            return true;
        }
        return false;
    }

    public String getQuery() { return query; }
    public void clear() { query = ""; focused = false; backspaceHeld = false; }
    public boolean isFocused() { return focused; }
    public void setFocused(boolean f) { this.focused = f; if (!f) backspaceHeld = false; }
}
