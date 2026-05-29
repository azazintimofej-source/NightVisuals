package fun.nightvisuals.gui;

import fun.nightvisuals.gui.utils.GuiStyle;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.color.ColorUtils;
import fun.nightvisuals.render.core.RenderContext;
import fun.nightvisuals.render.effects.GlowRenderer;
import fun.nightvisuals.render.effects.ShadowRenderer;
import fun.nightvisuals.render.shader.ShaderRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static fun.nightvisuals.gui.CsGUI.MODULE_GRID_BOTTOM_PAD;
import static fun.nightvisuals.gui.CsGUI.PANEL_H;
import static fun.nightvisuals.render.font.UIFont.fontNormal;

public class ModuleGrid {
    // ===== LOADER STYLE: larger cards, bigger radius, more padding =====
    private static final float MOD_W = 138f, MOD_H = 32f, MOD_GAP_X = 10f, MOD_GAP_Y = 6f, MOD_RADIUS = 10f;
    //                                       ^^^ was 26    ^^^ was 5         ^^^ was 6

    private Module.Category currentCategory = Module.Category.VISUALS;
    private String currentQuery = "";
    private Module hoveredModule;

    private List<ModuleCard> cards = new ArrayList<>();

    public void setCategory(Module.Category cat) {
        this.currentCategory = cat;
        rebuildCards();
    }

    public float getMaxScroll() {
        if (cards.isEmpty()) return 0f;
        int rows = (int) Math.ceil(cards.size() / 2f);
        return Math.max(0, rows * (MOD_H + MOD_GAP_Y) - (PANEL_H - MODULE_GRID_BOTTOM_PAD) + MOD_GAP_Y);
    }

    public void render(DrawContext context, float panelX, float gridY, float panelW, float viewH,
                       int mouseX, int mouseY, float scroll, float alpha, float t, int accent, String searchQuery) {

        if (!searchQuery.equals(currentQuery) || cards.isEmpty()) {
            this.currentQuery = searchQuery;
            rebuildCards();
        }

        MatrixStack matrices = context.getMatrices();
        RenderContext ctx = Render.ctx(context);

        hoveredModule = null;
        float gx = panelX + 16f;
        Render.beginScissor(panelX + 2, gridY, panelW - 4, viewH);

        matrices.push();
        matrices.translate(0, -scroll, 0);

        for (int i = 0; i < cards.size(); i++) {
            ModuleCard card = cards.get(i);
            float mx_ = gx + (i % 2) * (MOD_W + MOD_GAP_X);
            float my_ = gridY + (i / 2) * (MOD_H + MOD_GAP_Y);
            card.x = mx_;
            card.y = my_;

            boolean hov = isInside(mouseX, mouseY, mx_, my_ - scroll, MOD_W, MOD_H);
            if (hov && isInside(mouseX, mouseY, panelX, gridY, panelW, viewH)) {
                hoveredModule = card.getModule();
            }
            card.updateAnimations(hov, t + i * 0.4f, accent);

            float tog   = card.toggleAnim.getValue();
            float hov_  = card.hoverAnim.getSmoothValue();
            float press = card.pressAnim.getValue();
            float appear = card.appearAnim.getSmoothValue();
            int modAccent = card.colorAnim.get();

            float cardAlpha = alpha * appear;
            float appearScale = 0.92f + 0.08f * appear;
            float appearOffY = (1f - appear) * 8f;

            float scalePress = (1f - press * 0.02f) * appearScale;
            matrices.push();
            float cardCX = mx_ + MOD_W / 2f;
            float cardCY = my_ + MOD_H / 2f + appearOffY;
            matrices.translate(cardCX, cardCY, 0);
            matrices.scale(scalePress, scalePress, 1f);
            matrices.translate(-cardCX, -cardCY, 0);

            // ===== LOADER STYLE COLORS =====
            int cardBase = ColorUtils.lerpLinear(ClientColor.getCardColor(), ClientColor.getCardHoverColor(), 0.12f + hov_ * 0.7f);
            int cardBg = ColorUtils.lerp(cardBase, ColorUtils.withAlpha(modAccent, 0xFF), tog * 0.10f);
            int cardBorder = ColorUtils.lerpLinear(ClientColor.getBorderColor(), modAccent, Math.max(0.12f + hov_ * 0.25f, tog * 0.45f));

            // ===== LOADER STYLE SHADOW (deeper) =====
            if (ClientColor.isModern()) {
                ShadowRenderer.draw(ctx,
                        mx_ + 1f, my_ + appearOffY + 1.5f, MOD_W - 2f, MOD_H, MOD_RADIUS + 2f,
                        ColorUtils.withAlpha(ClientColor.getModernElevationColor(), (int) (cardAlpha * (80f + hov_ * 50f))),
                        3, 1.8f);
            } else {
                ShadowRenderer.draw(ctx,
                        mx_ + 1f, my_ + appearOffY + 1.5f, MOD_W - 2f, MOD_H, MOD_RADIUS + 1f,
                        ColorUtils.withAlpha(0xFF000000, (int) (cardAlpha * (40f + hov_ * 30f))),
                        2, 1.5f);
            }

            // ===== CARD BACKGROUND (loader radius 10) =====
            Render.roundedRect(ctx, mx_, my_ + appearOffY, MOD_W, MOD_H, MOD_RADIUS,
                    ColorUtils.withAlpha(cardBg, (int) (cardAlpha * 255f)));

            // ===== LOADER STYLE BORDER (always visible, like CardBorder in Dark.xaml) =====
            ShaderRenderer.drawRoundedWithBorder(ctx, mx_, my_ + appearOffY, MOD_W, MOD_H, MOD_RADIUS,
                    ColorUtils.TRANSPARENT, 0.8f,
                    ColorUtils.withAlpha(cardBorder, (int) (cardAlpha * 255f * (0.35f + hov_ * 0.35f + tog * 0.2f))));

            // ===== LOADER STYLE GLOW on toggle (like FocusBorder glow) =====
            if (tog > 0.05f) {
                GlowRenderer.drawSoft(ctx, mx_ - 1.5f, my_ + appearOffY - 1.5f, MOD_W + 3f, MOD_H + 3f, MOD_RADIUS + 2f,
                        ColorUtils.withAlpha(modAccent, (int) (tog * cardAlpha * 35f)), 5f);
            }

            // ===== LOADER STYLE HOVER GLOW =====
            if (hov_ > 0.05f) {
                GlowRenderer.drawSoft(ctx, mx_ - 1f, my_ + appearOffY - 1f, MOD_W + 2f, MOD_H + 2f, MOD_RADIUS + 1f,
                        ColorUtils.withAlpha(modAccent, (int) (hov_ * cardAlpha * 20f)), 4f);
            }

            // ===== TEXT =====
            int textColor = ColorUtils.lerpLinear(ClientColor.getSubTextColor(), ClientColor.getTextColor(),
                    Math.max(0.12f, tog * 0.9f + hov_ * 0.3f));
            matrices.push();
            matrices.translate(mx_ + 12f, my_ + appearOffY + (MOD_H / 2f) - 5.5f, 0);
            matrices.scale(0.7f, 0.7f, 1f);
            fontNormal.draw(context, card.getModule().getName(), 0, 0,
                    ColorUtils.withAlpha(textColor, (int) (cardAlpha * 255)));
            matrices.pop();

            // ===== TOGGLE SWITCH =====
            ToggleSwitch.render(ctx, mx_ + MOD_W - 24f, my_ + appearOffY + (MOD_H - 9f) / 2f,
                    tog, modAccent, cardAlpha, t, i);

            matrices.pop();
        }

        matrices.pop();
        Render.endScissor();
    }

    public Module getHoveredModule() {
        return hoveredModule;
    }

    private void rebuildCards() {
        cards = ModuleManager.modules.stream()
                .filter(m -> !fun.nightvisuals.servers.ServerManager.shouldHide(m))
                .filter(m -> currentQuery.isEmpty()
                        ? m.getCategory() == currentCategory
                        : m.getName().toLowerCase().contains(currentQuery.toLowerCase()))
                .map(m -> {
                    ModuleCard existing = cards.stream()
                            .filter(c -> c.getModule() == m)
                            .findFirst()
                            .orElse(null);
                    if (existing != null) return existing;
                    return new ModuleCard(m, ClientColor.getAccentColor());
                })
                .collect(Collectors.toList());
    }

    public Module handleClick(double mx, double my, float panelX, float gridY, float panelW, float viewH, float scroll, int button) {
        for (ModuleCard card : cards) {
            if (isInside(mx, my, card.x, card.y - scroll, MOD_W, MOD_H)
                    && isInside(mx, my, panelX, gridY, panelW, viewH)) {
                if (button == 0) {
                    card.pressAnim.setValue(1f);
                    card.pressAnim.setTarget(0f);
                }
                return card.getModule();
            }
        }
        return null;
    }

    private boolean isInside(double mx, double my, float rx, float ry, float w, float h) {
        return mx >= rx && mx <= rx + w && my >= ry && my <= ry + h;
    }
}
