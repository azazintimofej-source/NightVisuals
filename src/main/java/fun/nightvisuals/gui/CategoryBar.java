package fun.nightvisuals.gui;

import fun.nightvisuals.module.Module;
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
import net.minecraft.client.util.math.MatrixStack;

import static fun.nightvisuals.gui.CsGUI.CATEGORY_ROW_Y;
import static fun.nightvisuals.gui.CsGUI.PANEL_W;

public class CategoryBar {
    private Module.Category selectedCategory = Module.Category.VISUALS;
    private final AnimationUtils.Spring selectorAnim = AnimationUtils.Spring.spring();
    private final AnimationUtils.Spring widthAnim = AnimationUtils.Spring.spring();
    private final AnimationUtils.Spring viewTransition = AnimationUtils.Spring.smooth();
    private boolean animInited = false;
    private final SearchBar searchBar = new SearchBar();

    public Module.Category getSelectedCategory() {
        return selectedCategory;
    }

    public void setSelectedCategory(Module.Category category) {
        if (category == null) return;
        selectedCategory = category;
        int idx = getCatIndex(category);
        float targetX = idx * 58f;
        float targetW = UIFont.fontNormal != null
                ? UIFont.fontNormal.getWidth(catDisplayName(category)) * 0.7f
                : 36f;
        selectorAnim.setValue(targetX);
        selectorAnim.setTarget(targetX);
        widthAnim.setValue(targetW);
        widthAnim.setTarget(targetW);
        animInited = true;
    }

    public void render(DrawContext context, float x, float y, int mx, int my, float alpha, float t, int accent) {
        MatrixStack matrices = context.getMatrices();
        RenderContext ctx = Render.ctx(context);

        if (!animInited && UIFont.fontNormal != null) {
            int idx = getCatIndex(selectedCategory);
            float targetX = idx * 58f;
            float targetW = UIFont.fontNormal.getWidth(catDisplayName(selectedCategory)) * 0.7f;
            selectorAnim.setValue(targetX);
            selectorAnim.setTarget(targetX);
            widthAnim.setValue(targetW);
            widthAnim.setTarget(targetW);
            animInited = true;
        }

        selectorAnim.update();
        widthAnim.update();
        viewTransition.setTarget(1f);
        viewTransition.update();

        float startX = x + 16f;
        float startY = y + CATEGORY_ROW_Y;
        float pillH = 13f;
        float pillX = startX + selectorAnim.getValue() - 4f;
        float pillY = startY + 3f;
        float pillW = widthAnim.getValue() + 8f;

        // ===== LOADER STYLE: pill selector with shadow + larger radius =====
        if (ClientColor.isModern()) {
            ShadowRenderer.draw(ctx, pillX - 1f, pillY - 0.5f, pillW + 2f, pillH + 2f, 6f,
                    ColorUtils.withAlpha(ClientColor.getModernElevationColor(), (int) (alpha * 70f)), 2, 1.2f);
            Render.roundedRect(ctx, pillX, pillY, pillW, pillH, 6f,
                    ColorUtils.withAlpha(ClientColor.getCardHoverColor(), (int) (alpha * 255)));
        } else {
            Render.roundedRect(ctx, pillX, pillY, pillW, pillH, 6f,
                    ColorUtils.withAlpha(ClientColor.getCardHoverColor(), (int) (alpha * 255)));
        }

        // ===== LOADER STYLE: border on pill (like PillBorder) =====
        ShaderRenderer.drawRoundedWithBorder(ctx, pillX, pillY, pillW, pillH, 6f,
                ColorUtils.TRANSPARENT, 0.7f,
                ColorUtils.withAlpha(ClientColor.getBorderColor(), (int) (alpha * 80f)));

        // ===== LOADER STYLE: gradient underline indicator (like TabIndicator) =====
        float underlineX = pillX + 2f;
        float underlineY = startY + pillH + 3.5f;
        float underlineW = pillW - 4f;

        // Gradient line: accent -> accentSecondary (like loader TabIndicator gradient)
        ShaderRenderer.drawRoundedHorizontalGradient(ctx, underlineX, underlineY, underlineW, 2f, 1f,
                ColorUtils.withAlpha(accent, (int) (alpha * 200f)),
                ColorUtils.withAlpha(0xFFc026d3, (int) (alpha * 200f)));

        // Glow under the indicator line
        GlowRenderer.drawSoft(ctx, underlineX - 1f, underlineY - 1f, underlineW + 2f, 4f, 2f,
                ColorUtils.withAlpha(accent, (int) (alpha * 40f)), 4f);

        // ===== CATEGORY TEXT =====
        int i = 0;
        for (Module.Category cat : Module.Category.values()) {
            if (cat.name().equalsIgnoreCase("CONFIGS")) continue;

            float catX = startX + i * 58f;
            boolean active = cat == selectedCategory;
            boolean hov = isInside(mx, my, catX - 5, startY - 2, 53, pillH + 4);

            int col;
            if (active) {
                col = ClientColor.isNeon()
                        ? ColorUtils.lerp(ClientColor.getTextColor(), accent, 0.15f)
                        : ClientColor.getTextColor();
            } else if (hov) {
                col = ColorUtils.withAlpha(ClientColor.getSubTextColor(), 0xCC);
            } else {
                col = ColorUtils.withAlpha(ClientColor.getSubTextColor(), 0x70);
            }

            matrices.push();
            matrices.translate(catX, startY + 2.3f, 0);
            matrices.scale(0.7f, 0.7f, 1f);

            UIFont.fontNormal.draw(context, catDisplayName(cat), 0, 0, ColorUtils.withAlpha(col, (int) (alpha * 255)));

            matrices.pop();
            i++;
        }

        // ===== LOADER STYLE SEARCH BAR (with border) =====
        searchBar.render(context, (int) (x + PANEL_W - 96f), (int) (startY + 2f), 82, 13, alpha);
    }

    public Module.Category handleClick(double mx, double my, float x, float y) {
        float startX = x + 16f;
        float startY = y + CATEGORY_ROW_Y;
        int i = 0;
        for (Module.Category cat : Module.Category.values()) {
            if (cat.name().equalsIgnoreCase("CONFIGS")) continue;
            if (isInside(mx, my, startX + i * 58f - 5, startY - 2, 53, 22)) {
                selectedCategory = cat;
                int idx = getCatIndex(cat);
                selectorAnim.setTarget(idx * 58f);
                widthAnim.setTarget(UIFont.fontNormal.getWidth(catDisplayName(cat)) * 0.7f);
                viewTransition.setValue(0f);
                viewTransition.setTarget(1f);
                return cat;
            }
            i++;
        }
        return null;
    }

    private int getCatIndex(Module.Category target) {
        int i = 0;
        for (Module.Category cat : Module.Category.values()) {
            if (cat.name().equalsIgnoreCase("CONFIGS")) continue;
            if (cat == target) return i;
            i++;
        }
        return 0;
    }

    private static String catDisplayName(Module.Category cat) {
        String name = cat.name();
        return name.charAt(0) + name.substring(1).toLowerCase();
    }

    private boolean isInside(double mx, double my, float rx, float ry, float w, float h) {
        return mx >= rx && mx <= rx + w && my >= ry && my <= ry + h;
    }

    public SearchBar getSearchBar() {
        return searchBar;
    }

    public float getViewTransition() {
        return viewTransition.getSmoothValue();
    }
}
