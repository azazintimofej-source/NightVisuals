package fun.nightvisuals.gui.utils;

import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.color.ColorUtils;
import fun.nightvisuals.render.core.RenderContext;
import fun.nightvisuals.render.effects.GlowRenderer;
import fun.nightvisuals.render.effects.ShadowRenderer;
import fun.nightvisuals.render.shader.ShaderRenderer;
import fun.nightvisuals.render.shapes.OutlineRenderer;
import net.minecraft.client.util.math.MatrixStack;

/**
 * GuiStyle - updated with loader visual style.
 * Key changes:
 * - Larger corner radii (matching loader's CornerRadius=22/12/10)
 * - Deeper shadows (loader's DropShadowEffect BlurRadius=35)
 * - Gradient accent elements
 * - Glow effects on interactive elements
 */
public final class GuiStyle {

    private GuiStyle() {}

    // ===== Loader gradient colors =====
    private static final int GRAD_START = 0xFF6d28d9;
    private static final int GRAD_MID   = 0xFFa855f7;
    private static final int GRAD_END   = 0xFFc026d3;

    public static int accent()          { return ClientColor.getAccentColor(); }
    public static int accentSecondary() { return ClientColor.getAccentSecondaryColor(); }
    public static int bg()              { return ClientColor.getBGColor(); }
    public static int panel()           { return ClientColor.getPanelColor(); }
    public static int card()            { return ClientColor.getCardColor(); }
    public static int cardHover()       { return ClientColor.getCardHoverColor(); }
    public static int text()            { return ClientColor.getTextColor(); }
    public static int textMuted()       { return ClientColor.getSubTextColor(); }

    public static int outline(boolean hovered) {
        int alpha = hovered ? 125 : 70;
        return ColorUtils.withAlpha(accent(), alpha);
    }

    public static int fill(boolean hovered) {
        return hovered ? ColorUtils.lerp(card(), cardHover(), 0.65f) : card();
    }

    // ===== Loader-style floating panel (CornerRadius=14 from dialogs) =====
    public static void floatingPanel(MatrixStack matrices, float x, float y, float w, float h, float radius, float alpha) {
        RenderContext ctx = Render.ctx(matrices);
        int a = (int) (alpha * 255f);

        // Loader shadow (deeper than before)
        ShadowRenderer.draw(ctx, x - 3f, y - 1f, w + 6f, h + 4f, radius + 3f,
                ColorUtils.withAlpha(0xFF000000, (int) (alpha * 140f)), 3, 1.8f);

        ShaderRenderer.drawRounded(ctx, x, y, w, h, radius, ColorUtils.withAlpha(panel(), a));

        // Loader-style border
        ShaderRenderer.drawRoundedWithBorder(ctx, x, y, w, h, radius, ColorUtils.TRANSPARENT, 1f,
                ColorUtils.withAlpha(ClientColor.getBorderColor(), (int) (a * 0.4f)));
    }

    // ===== Loader-style slot/card (CornerRadius=12) =====
    public static void slot(MatrixStack matrices, float x, float y, float w, float h, float radius, boolean hovered, float alpha) {
        RenderContext ctx = Render.ctx(matrices);
        int a = (int) (alpha * 255f);

        if (hovered) {
            ShadowRenderer.draw(ctx, x - 2f, y - 1f, w + 4f, h + 4f, radius + 2f,
                    ColorUtils.withAlpha(ClientColor.getModernElevationColor(), (int) (alpha * 120f)), 2, 1.5f);
        }
        ShaderRenderer.drawRounded(ctx, x, y, w, h, radius, ColorUtils.withAlpha(fill(hovered), a));

        // Loader-style border on cards
        ShaderRenderer.drawRoundedWithBorder(ctx, x, y, w, h, radius, ColorUtils.TRANSPARENT, 1f,
                ColorUtils.withAlpha(ClientColor.getBorderColor(), (int) (a * (hovered ? 0.5f : 0.3f))));
    }

    public static void section(MatrixStack matrices, float x, float y, float w, float h, float radius, float alpha) {
        RenderContext ctx = Render.ctx(matrices);
        int a = (int) (alpha * 255f);

        ShadowRenderer.draw(ctx, x - 2f, y - 1f, w + 4f, h + 3f, radius + 2f,
                ColorUtils.withAlpha(ClientColor.getModernElevationColor(), (int) (alpha * 80f)), 2, 1f);
        ShaderRenderer.drawRounded(ctx, x, y, w, h, radius, ColorUtils.withAlpha(card(), (int) (a * 0.92f)));
        ShaderRenderer.drawRoundedWithBorder(ctx, x, y, w, h, radius, ColorUtils.TRANSPARENT, 1f,
                ColorUtils.withAlpha(ClientColor.getBorderColor(), (int) (a * 0.35f)));
    }

    // ===== Loader-style gradient accent pill (like InjectButton gradient) =====
    public static void accentPill(MatrixStack matrices, float x, float y, float w, float h, float radius, float alpha) {
        RenderContext ctx = Render.ctx(matrices);
        int a = (int) (alpha * 255f);

        // Loader gradient: #6d28d9 -> #a855f7 -> #c026d3
        ShaderRenderer.drawRoundedHorizontalGradient(ctx, x, y, w / 2f, h, radius,
                ColorUtils.withAlpha(GRAD_START, a), ColorUtils.withAlpha(GRAD_MID, a));
        ShaderRenderer.drawRoundedHorizontalGradient(ctx, x + w / 2f, y, w / 2f, h, radius,
                ColorUtils.withAlpha(GRAD_MID, a), ColorUtils.withAlpha(GRAD_END, a));

        // Loader-style button glow (DropShadowEffect BlurRadius=12 Color=#7832F0)
        GlowRenderer.drawSoft(ctx, x - 2f, y - 1f, w + 4f, h + 3f, radius + 2f,
                ColorUtils.withAlpha(0xFF7832F0, (int) (a * 0.25f)), 6f);
    }

    // ===== Loader-style ghost button (InputBg + InputBorder) =====
    public static void ghostButton(MatrixStack matrices, float x, float y, float w, float h, float radius, boolean hovered, float alpha) {
        RenderContext ctx = Render.ctx(matrices);
        int a = (int) (alpha * 255f);

        int bg = hovered ? ColorUtils.lerp(card(), cardHover(), 0.65f) : card();
        ShaderRenderer.drawRounded(ctx, x, y, w, h, radius, ColorUtils.withAlpha(bg, a));
        ShaderRenderer.drawRoundedWithBorder(ctx, x, y, w, h, radius, ColorUtils.TRANSPARENT, 1f,
                ColorUtils.withAlpha(ClientColor.getBorderColor(), (int) (a * (hovered ? 0.5f : 0.3f))));

        if (hovered) {
            OutlineRenderer.roundedOutline(ctx, x, y, w, h, radius, 0.7f,
                    ColorUtils.withAlpha(accent(), (int)(alpha * 90f)));
        }
    }

    // ===== Loader-style accent button (like InjectButtonStyle with hover) =====
    public static void accentButton(MatrixStack matrices, float x, float y, float w, float h, float radius, boolean hovered, float alpha) {
        RenderContext ctx = Render.ctx(matrices);
        int a = (int)(alpha * 255f);

        if (hovered) {
            // Loader hover: PillBg background + Accent border
            ShaderRenderer.drawRounded(ctx, x, y, w, h, radius,
                    ColorUtils.withAlpha(ClientColor.getCardHoverColor(), (int)(alpha * 80f)));
            OutlineRenderer.roundedOutline(ctx, x, y, w, h, radius, 0.7f,
                    ColorUtils.withAlpha(accent(), (int)(alpha * 200f)));
            // Glow on hover
            GlowRenderer.drawSoft(ctx, x - 1f, y - 1f, w + 2f, h + 2f, radius + 1f,
                    ColorUtils.withAlpha(accent(), (int)(alpha * 30f)), 4f);
        } else {
            // Loader default: InputBg + InputBorder
            ShaderRenderer.drawRounded(ctx, x, y, w, h, radius,
                    ColorUtils.withAlpha(card(), (int)(alpha * 40f)));
            OutlineRenderer.roundedOutline(ctx, x, y, w, h, radius, 0.7f,
                    ColorUtils.withAlpha(accent(), (int)(alpha * 120f)));
        }
    }

    // ===== Loader-style destructive button (red hover like SecondaryButton) =====
    public static void destructiveButton(MatrixStack matrices, float x, float y, float w, float h, float radius, boolean hovered, float alpha) {
        RenderContext ctx = Render.ctx(matrices);
        int a = (int) (alpha * 255f);

        if (hovered) {
            // Loader: #30ef4444 border, #ef4444 text, #08ef4444 bg
            ShaderRenderer.drawRounded(ctx, x, y, w, h, radius,
                    ColorUtils.withAlpha(0xFFef4444, (int) (alpha * 8f)));
            ShaderRenderer.drawRoundedWithBorder(ctx, x, y, w, h, radius, ColorUtils.TRANSPARENT, 1f,
                    ColorUtils.withAlpha(0xFFef4444, (int) (alpha * 48f)));
            ShadowRenderer.draw(ctx, x - 2f, y - 1f, w + 4f, h + 3f, radius + 2f,
                    ColorUtils.withAlpha(0xFFef4444, (int) (alpha * 40f)), 2, 1.5f);
        } else {
            int fill = ClientColor.getDestructiveDarkColor();
            ShaderRenderer.drawRounded(ctx, x, y, w, h, radius, ColorUtils.withAlpha(fill, a));
            ShaderRenderer.drawRoundedWithBorder(ctx, x, y, w, h, radius, ColorUtils.TRANSPARENT, 1f,
                    ColorUtils.withAlpha(ClientColor.getBorderColor(), (int) (a * 0.3f)));
        }
    }

    public static void overlay(MatrixStack matrices, float x, float y, float w, float h, float alpha) {
        RenderContext ctx = Render.ctx(matrices);
        // Loader overlay: #CC000000 background with CornerRadius=20
        ShaderRenderer.drawRounded(ctx, x, y, w, h, 20f,
                ColorUtils.withAlpha(0xFF000000, (int) (alpha * 0.8f * 255f)));
    }

    // ===== Loader-style header line (gradient accent) =====
    public static void headerLine(MatrixStack matrices, float x, float y, float w, float alpha) {
        RenderContext ctx = Render.ctx(matrices);
        int left  = ColorUtils.withAlpha(accent(), (int) (alpha * 150f));
        int right = ColorUtils.withAlpha(ColorUtils.lerp(accentSecondary(), ClientColor.getHeaderDimColor(), 0.48f), (int) (alpha * 72f));

        ShaderRenderer.drawRoundedHorizontalGradient(ctx, x, y, w, 1.1f, 0.6f, left, right);
        GlowRenderer.drawSoft(ctx, x, y - 0.3f, w, 1.6f, 1f,
                ColorUtils.withAlpha(accent(), (int) (alpha * 18f)), 3f);
    }

    public static void thinScrollbar(MatrixStack matrices, float x, float y, float h, float thumbY, float thumbH, float alpha, boolean active) {
        float trackAlpha = 0.25f;
        float thumbAlpha = active ? 0.9f : 0.6f;

        Render.roundedRect(matrices, x, y, 2f, h, 1f, Render.reAlpha(ClientColor.getSeparatorColor(), alpha * trackAlpha));
        Render.roundedRect(matrices, x, thumbY, 2f, thumbH, 1f, Render.reAlpha(accent(), alpha * thumbAlpha));
    }

    // ===== Module card (loader-style with border always visible) =====
    public static void moduleCard(MatrixStack matrices, float x, float y, float w, float h, float radius,
                                  int cardBg, int cardBorder, float hoverProgress, float toggleProgress,
                                  int modAccent, float alpha, float time) {
        RenderContext ctx = Render.ctx(matrices);
        int a = (int) (alpha * 255f);

        // Card background
        Render.roundedRect(ctx, x, y, w, h, radius, ColorUtils.withAlpha(cardBg, a));

        // Loader-style: always show border (like CardBorder in Dark.xaml)
        ShaderRenderer.drawRoundedWithBorder(ctx, x, y, w, h, radius, ColorUtils.TRANSPARENT, 0.8f,
                ColorUtils.withAlpha(cardBorder, (int) (a * (0.3f + hoverProgress * 0.4f))));

        // Accent glow when toggled (like FocusBorder glow in loader)
        if (toggleProgress > 0.05f) {
            GlowRenderer.drawSoft(ctx, x - 1f, y - 1f, w + 2f, h + 2f, radius + 1f,
                    ColorUtils.withAlpha(modAccent, (int) (toggleProgress * alpha * 30f)), 4f);
        }
    }

    // ===== Side button (loader-style with accent indicator) =====
    public static void sideButton(MatrixStack matrices, float x, float y, float w, float h, float radius,
                                  boolean lit, int accent, float alpha, float time, int idx) {
        RenderContext ctx = Render.ctx(matrices);
        int a = (int) (alpha * 255f);

        // Loader-style shadow
        ShadowRenderer.draw(ctx, x - 1f, y, w + 2f, h + 2f, radius + 2f,
                ColorUtils.withAlpha(ClientColor.getModernElevationColor(), (int) (alpha * 100f)), 2, 1.5f);

        int cardColor = lit ? ClientColor.getCardHoverColor() : ClientColor.getCardColor();
        Render.roundedRect(ctx, x, y, w, h, radius, ColorUtils.withAlpha(cardColor, a));

        // Loader-style border
        ShaderRenderer.drawRoundedWithBorder(ctx, x, y, w, h, radius, ColorUtils.TRANSPARENT, 0.7f,
                ColorUtils.withAlpha(ClientColor.getBorderColor(), (int) (a * 0.3f)));

        if (lit) {
            // Accent indicator line (left side)
            Render.roundedRect(ctx, x + 1.5f, y + 4f, 2f, h - 8f, 1f,
                    ColorUtils.withAlpha(accent, (int) (alpha * 200f)));
            // Glow effect
            GlowRenderer.drawSoft(ctx, x - 2f, y - 2f, w + 4f, h + 4f, radius + 2f,
                    ColorUtils.withAlpha(accent, (int) (a * 0.15f)), 6f);
        }
    }
}
