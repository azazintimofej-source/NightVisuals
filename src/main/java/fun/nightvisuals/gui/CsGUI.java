package fun.nightvisuals.gui;

import fun.nightvisuals.client.util.CursorHoverProvider;
import fun.nightvisuals.client.util.CursorManager;
import fun.nightvisuals.gui.components.SettingsPanel;
import fun.nightvisuals.config.ConfigManager;
import fun.nightvisuals.gui.panel.PanelRegistry;
import fun.nightvisuals.gui.panel.SubPanel;
import fun.nightvisuals.gui.utils.GUIParticles;
import fun.nightvisuals.gui.utils.GuiScrollHelper;
import fun.nightvisuals.gui.utils.GuiStyle;
import fun.nightvisuals.gui.utils.GuiTextHelper;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.notifications.NotificationManager;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.animation.AnimationUtils;
import fun.nightvisuals.render.color.ColorUtils;
import fun.nightvisuals.render.core.RenderContext;
import fun.nightvisuals.render.effects.GlowRenderer;
import fun.nightvisuals.render.effects.ShadowRenderer;
import fun.nightvisuals.render.font.UIFont;
import fun.nightvisuals.render.shader.ShaderRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

public class CsGUI extends Screen implements CursorHoverProvider {

    public static float x = -1;
    public static float y = -1;

    // ===== LAYOUT (updated to loader style) =====
    static final float PANEL_W = 320f;
    static final float PANEL_H = 224f;
    static final float PANEL_RADIUS = 22f;  // was 13f -> loader uses 22
    static final float HEADER_LINE_Y = 18f;
    static final float CATEGORY_ROW_Y = 28f;
    static final float MODULE_GRID_Y = 52f;
    static final float MODULE_GRID_BOTTOM_PAD = 76f;
    static final float HEADER_LINE_INSET = 16f;
    static final float HEADER_HANDLE_SIZE = 7f;

    private boolean dragging;
    private boolean draggingHeaderHandle;
    private float dragX;
    private float dragY;
    private float headerGradientPos = 0.5f;

    private final AnimationUtils.Spring openAnim = AnimationUtils.Spring.smooth();
    private final AnimationUtils.Spring scrollSpring = AnimationUtils.Spring.smooth();
    private final AnimationUtils.Spring tooltipAnim = AnimationUtils.Spring.smooth();
    private final AnimationUtils.Spring viewFadeAnim = AnimationUtils.Spring.smooth();
    private float scroll;
    private float targetScroll;
    private float maxScroll;
    private String lastTooltipText = "";

    private ActiveView activeView = ActiveView.MODULES;
    private final CategoryBar categoryBar = new CategoryBar();
    private final ModuleGrid moduleGrid = new ModuleGrid();
    private final SideButtons sideButtons = new SideButtons();
    private final GUIBackground background = new GUIBackground();
    private final SettingsPanel settingsPanel = new SettingsPanel();
    private final GUIParticles guiParticles = new GUIParticles();

    public enum ActiveView {
        MODULES, CONFIG, FRIENDS, BINDS
    }

    public CsGUI() {
        super(Text.literal("NightVisuals"));
        PanelRegistry.init();
    }

    @Override
    protected void init() {
        super.init();
        if (x == -1 || y == -1) {
            x = (width - PANEL_W) / 2f;
            y = (height - PANEL_H) / 2f + 12f;
        }
        if (client != null && client.options.getFullscreen().getValue()) {
            y = Math.max(34f, (height - PANEL_H) / 2f - 8f);
        }
        openAnim.setValue(0f);
        openAnim.setTarget(1f);
        viewFadeAnim.setValue(1f);
        viewFadeAnim.setTarget(1f);
        scrollSpring.setValue(0f);
        scroll = 0f;
        targetScroll = 0f;
        categoryBar.getSearchBar().clear();
        clampPanelToScreen();
        restoreSavedState();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        MatrixStack matrices = context.getMatrices();
        clampPanelToScreen();
        openAnim.update();
        viewFadeAnim.update();
        float alpha = MathHelper.clamp(openAnim.getSmoothValue(), 0f, 1f);
        if (alpha < 0.01f) return;

        float time = System.currentTimeMillis() / 1000f;
        RenderContext ctx = Render.ctx(context);

        float scale = 0.96f + (AnimationUtils.easeOutBack(alpha) * 0.04f);
        float yOffset = (1f - AnimationUtils.easeOutCubic(alpha)) * 18f;

        float s = MathHelper.clamp(scale, 0.96f, 1.0f);
        float panelX = x + (1f - s) * (PANEL_W * 0.5f);
        float panelY = y + (1f - s) * (PANEL_H * 0.5f) + yOffset;
        float panelW = PANEL_W * s;
        float panelH = PANEL_H * s;
        int accentMain = GuiStyle.accent();

        background.renderBlurred(ctx, width, height, panelX, panelY, panelW, panelH, alpha, time, accentMain);
        guiParticles.draw(context, mouseX, mouseY);

        matrices.push();
        applyTransform(matrices, s, yOffset);

        drawPanelFrame(ctx, alpha, time, activeView == ActiveView.MODULES);

        float viewAlpha = alpha * viewFadeAnim.getSmoothValue();

        if (activeView == ActiveView.MODULES) {
            categoryBar.render(context, x, y, mouseX, mouseY, viewAlpha, time, accentMain);

            String query = categoryBar.getSearchBar().getQuery();
            float gridY = y + MODULE_GRID_Y;
            float gridH = PANEL_H - MODULE_GRID_BOTTOM_PAD;

            maxScroll = moduleGrid.getMaxScroll();
            targetScroll = MathHelper.clamp(targetScroll, 0f, maxScroll);
            scrollSpring.setTarget(targetScroll);
            scrollSpring.update();
            scroll = GuiScrollHelper.smooth(scroll, scrollSpring.getValue(), 0.24f);

            moduleGrid.render(context, x, gridY, PANEL_W, gridH, mouseX, mouseY, scroll, viewAlpha, time, accentMain, query);
            drawBottomTooltip(context, viewAlpha);
        } else {
            drawCloseButton(ctx, mouseX, mouseY, viewAlpha);
            SubPanel panel = PanelRegistry.getPanel(activeView);
            if (panel != null) {
                panel.render(context, x, y, PANEL_W, PANEL_H, mouseX, mouseY, viewAlpha);
            }
        }

        sideButtons.render(ctx, matrices, x - 40f, y, PANEL_H, mouseX, mouseY, alpha, time, accentMain, activeView);
        matrices.pop();

        if (settingsPanel.isVisible() && activeView == ActiveView.MODULES) {
            settingsPanel.render(context, mouseX, mouseY, delta);
        }

        NotificationManager.render(context);
        int mx = (int)(client.mouse.getX() * client.getWindow().getScaledWidth() / (double)client.getWindow().getWidth());
        int my = (int)(client.mouse.getY() * client.getWindow().getScaledHeight() / (double)client.getWindow().getHeight());
        CursorManager.setHover(isCursorHovering(mx, my));
    }

    // ===== PANEL FRAME (loader style applied) =====
    private void drawPanelFrame(RenderContext ctx, float alpha, float time, boolean showHeader) {
        int a = (int) (alpha * 255f);
        int solidPanel = ClientColor.getPanelColor() | 0xFF000000;

        // --- Shadow removed per user request ---

        // --- Panel background with loader radius (22) ---
        ShaderRenderer.drawRounded(ctx, x, y, PANEL_W, PANEL_H, PANEL_RADIUS,
                ColorUtils.withAlpha(solidPanel, a));

        // --- Panel border removed per user request ---

        // --- Corner glows removed per user request ---

        // --- Loader-style top accent line (gradient: transparent -> accent -> transparent) ---
        float topLineX = x + 50f;
        float topLineW = PANEL_W - 100f;
        float topLineY = y + 0.5f;
        ShaderRenderer.drawRoundedHorizontalGradient(ctx, topLineX, topLineY, topLineW / 2f, 1f, 0.5f,
                ColorUtils.withAlpha(GuiStyle.accent(), 0),
                ColorUtils.withAlpha(GuiStyle.accent(), (int) (alpha * 80f)));
        ShaderRenderer.drawRoundedHorizontalGradient(ctx, topLineX + topLineW / 2f, topLineY, topLineW / 2f, 1f, 0.5f,
                ColorUtils.withAlpha(GuiStyle.accent(), (int) (alpha * 80f)),
                ColorUtils.withAlpha(GuiStyle.accent(), 0));

        if (showHeader) {
            drawPanelHeader(ctx, alpha, time);
        }
    }

    private void drawPanelHeader(RenderContext ctx, float alpha, float time) {
        float lineY = y + HEADER_LINE_Y;
        float lineX = x + HEADER_LINE_INSET;
        float lineW = PANEL_W - HEADER_LINE_INSET * 2f;
        float handleCenterX = lineX + lineW * headerGradientPos;
        float leftW = Math.max(0f, handleCenterX - lineX);
        float rightW = Math.max(0f, (lineX + lineW) - handleCenterX);

        int left = ColorUtils.withAlpha(GuiStyle.accent(), (int) (alpha * 160f));
        int right = ColorUtils.withAlpha(ColorUtils.lerp(GuiStyle.accent(), ClientColor.getHeaderDimColor(), 0.55f), (int) (alpha * 72f));

        ShaderRenderer.drawRoundedHorizontalGradient(ctx, lineX, lineY, lineW, 1.1f, 0.6f,
                ColorUtils.withAlpha(ClientColor.getHeaderDimColor(), (int) (alpha * 130f)),
                ColorUtils.withAlpha(ClientColor.getHeaderDimColor(), (int) (alpha * 130f)));
        if (leftW > 0.01f)
            ShaderRenderer.drawRoundedHorizontalGradient(ctx, lineX, lineY, leftW, 1.1f, 0.6f,
                    ColorUtils.withAlpha(ClientColor.getHeaderDimColor(), (int) (alpha * 130f)), left);
        if (rightW > 0.01f)
            ShaderRenderer.drawRoundedHorizontalGradient(ctx, handleCenterX, lineY, rightW, 1.1f, 0.6f, left, right);

        drawHeaderHandle(ctx, handleCenterX, lineY + 0.55f, alpha, time);
    }

    private void drawHeaderHandle(RenderContext ctx, float centerX, float centerY, float alpha, float time) {
        float size = HEADER_HANDLE_SIZE;
        float hx = Math.round(centerX - size / 2f);
        float hy = Math.round(centerY - size / 2f);

        int fill = ColorUtils.withAlpha(GuiStyle.accent(), (int) (alpha * 255f));
        ShaderRenderer.drawRounded(ctx, hx, hy, size, size, 2.4f, fill);
    }

    private void drawBottomTooltip(DrawContext context, float alpha) {
        Module hovered = moduleGrid.getHoveredModule();
        if (hovered != null && hovered.getDescription() != null && !hovered.getDescription().isEmpty()) {
            lastTooltipText = hovered.getDescription();
        }

        tooltipAnim.setTarget(hovered != null ? 1f : 0f);
        tooltipAnim.update();
        float show = tooltipAnim.getSmoothValue() * alpha;
        if (show < 0.02f || lastTooltipText.isEmpty()) return;

        String text = lastTooltipText;
        float textScale = GuiTextHelper.fitScale(UIFont.fontSmall, text, PANEL_W - 90f, 0.66f, 0.54f);
        float textWidth = UIFont.fontSmall.getWidth(text) * textScale;
        float boxW = Math.max(106f, Math.min(176f, textWidth + 18f));
        float boxH = 16f + show * 2f;
        float boxX = x + (PANEL_W - boxW) / 2f;
        float boxY = y + PANEL_H - 21f - (1f - show) * 4f;

        RenderContext ctx = Render.ctx(context);

        ShaderRenderer.drawRounded(ctx, boxX, boxY, boxW, boxH, 8f,
                ColorUtils.withAlpha(ClientColor.getPanelColor(), (int) (show * 255f)));

        int textColor = ColorUtils.withAlpha(GuiStyle.text(), (int) (show * 255f));
        int accentColor = ColorUtils.withAlpha(GuiStyle.accent(), (int) (show * 220f));

        GuiTextHelper.drawGradientCentered(context, UIFont.fontSmall, text, boxX + boxW / 2f, boxY + boxH / 2f + 0.2f, textScale, textColor, accentColor);
    }

    private void drawCloseButton(RenderContext ctx, int mx, int my, float alpha) {
        float btnSize = 18f;
        float btnX = x + PANEL_W - btnSize - 6f;
        float btnY = y + 3.5f;
        boolean hovered = isSubViewCloseHovered(mx, my);

        DrawContext dc = ctx.getDrawContext();
        if (dc == null) return;

        float scale = 0.9f;
        float iconY = (btnSize / 2f) - (UIFont.fontSmall.getHeight() * scale / 2f);
        int a = (int) (alpha * 255f);
        int color = hovered ? ClientColor.getErrorColor() : GuiStyle.textMuted();
        MatrixStack ms = ctx.getMatrixStack();
        ms.push();
        ms.translate(btnX - 1f, btnY + iconY - 0.5f, 0);
        ms.scale(scale, scale, 1f);
        UIFont.fontSmall.draw(dc, "x", 0, 0, (a << 24) | (color & 0xFFFFFF));
        ms.pop();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (settingsPanel.isVisible() && activeView == ActiveView.MODULES && settingsPanel.isMouseOver(mx, my)) {
            boolean handled = settingsPanel.mouseClicked(mx, my, button);
            saveGuiState();
            return handled;
        }

        ActiveView clickedView = sideButtons.handleClick(mx, my, x - 40f, y, PANEL_H);
        if (clickedView != null) {
            switchView(clickedView);
            return true;
        }

        if (activeView != ActiveView.MODULES) {
            if (isSubViewCloseHovered(mx, my)) {
                settingsPanel.close();
                saveGuiState();
                switchView(ActiveView.MODULES);
                return true;
            }
            SubPanel panel = PanelRegistry.getPanel(activeView);
            return panel != null && panel.mouseClicked(mx, my, button);
        }

        if (categoryBar.getSearchBar().mouseClicked(mx, my, button)) return true;
        categoryBar.getSearchBar().setFocused(false);

        Module.Category clickedCat = categoryBar.handleClick(mx, my, x, y);
        if (clickedCat != null) {
            moduleGrid.setCategory(clickedCat);
            categoryBar.getSearchBar().clear();
            targetScroll = 0f;
            saveGuiState();
            return true;
        }

        Module clickedMod = moduleGrid.handleClick(mx, my, x, y + MODULE_GRID_Y, PANEL_W, PANEL_H - MODULE_GRID_BOTTOM_PAD, scroll, button);
        if (clickedMod != null) {
            if (button == 0) {
                clickedMod.toggle();
                ConfigManager.requestAutoSave();
                NotificationManager.show(
                        clickedMod.getName(),
                        clickedMod.isEnabled() ? "Enabled" : "Disabled",
                        clickedMod.isEnabled() ? NotificationManager.Type.SUCCESS : NotificationManager.Type.ERROR
                );
            } else if (button == 1) {
                settingsPanel.open(clickedMod, (int) x, (int) y, (int) PANEL_W, (int) PANEL_H);
                saveGuiState();
            }
            return true;
        }

        if (button == 0 && isInside(mx, my, x, y, PANEL_W, 32f)) {
            if (isOnHeaderHandle(mx, my)) {
                draggingHeaderHandle = true;
                updateHeaderHandle(mx);
                return true;
            }
            dragging = true;
            dragX = (float) (mx - x);
            dragY = (float) (my - y);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontalAmount, double verticalAmount) {
        if (settingsPanel.isVisible() && activeView == ActiveView.MODULES && settingsPanel.isMouseOver(mx, my)) {
            return settingsPanel.onMouseScroll(mx, my, verticalAmount);
        }

        if (activeView != ActiveView.MODULES) {
            SubPanel panel = PanelRegistry.getPanel(activeView);
            return panel != null && panel.mouseScrolled(mx, my, verticalAmount);
        }

        if (isInside(mx, my, x, y + MODULE_GRID_Y, PANEL_W, PANEL_H - MODULE_GRID_BOTTOM_PAD)) {
            maxScroll = moduleGrid.getMaxScroll();
            targetScroll = GuiScrollHelper.wheel(targetScroll, verticalAmount, 34f, 0f, maxScroll);
            scrollSpring.setTarget(targetScroll);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (settingsPanel.isVisible() && activeView == ActiveView.MODULES) {
            settingsPanel.onKey(keyCode, modifiers);
            if (keyCode == 256) {
                settingsPanel.close();
                saveGuiState();
            }
            return true;
        }

        if (activeView != ActiveView.MODULES) {
            SubPanel panel = PanelRegistry.getPanel(activeView);
            if (panel != null) panel.keyPressed(keyCode, scanCode, modifiers);
            if (keyCode == 256) switchView(ActiveView.MODULES);
            return true;
        }

        if (categoryBar.getSearchBar().keyPressed(keyCode, scanCode, modifiers)) return true;
        if (keyCode == 256) {
            close();
            return true;
        }
        return false;
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (settingsPanel.isVisible() && activeView == ActiveView.MODULES) {
            settingsPanel.onKeyReleased(keyCode);
            return true;
        }

        if (activeView == ActiveView.MODULES) {
            if (categoryBar.getSearchBar().keyReleased(keyCode)) return true;
        } else {
            SubPanel panel = PanelRegistry.getPanel(activeView);
            if (panel != null) panel.keyReleased(keyCode);
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (settingsPanel.isVisible() && activeView == ActiveView.MODULES) {
            settingsPanel.onChar(chr);
            return true;
        }

        if (activeView != ActiveView.MODULES) {
            SubPanel panel = PanelRegistry.getPanel(activeView);
            return panel != null && panel.charTyped(chr, modifiers);
        }
        return categoryBar.getSearchBar().charTyped(chr, modifiers);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (settingsPanel.isVisible() && activeView == ActiveView.MODULES && settingsPanel.mouseDragged(mx, my, button, dx, dy)) {
            return true;
        }
        if (dragging) {
            x = (float) (mx - dragX);
            y = (float) (my - dragY);
            clampPanelToScreen();
            if (settingsPanel.isVisible() && activeView == ActiveView.MODULES) {
                settingsPanel.alignToGui((int) x, (int) y, (int) PANEL_W, (int) PANEL_H);
            }
            return true;
        }
        if (draggingHeaderHandle) {
            updateHeaderHandle(mx);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = false;
        draggingHeaderHandle = false;
        boolean wasVisible = settingsPanel.isVisible();
        settingsPanel.mouseReleased(mx, my, button);
        if (wasVisible != settingsPanel.isVisible()) {
            saveGuiState();
        }
        return false;
    }

    private void switchView(ActiveView newView) {
        activeView = newView;
        viewFadeAnim.setValue(0f);
        viewFadeAnim.setTarget(1f);
        SubPanel panel = PanelRegistry.getPanel(activeView);
        if (panel != null) panel.resetAnim();
        categoryBar.getSearchBar().setFocused(false);
        saveGuiState();
    }

    private void restoreSavedState() {
        GuiStateManager.State saved = GuiStateManager.getState();

        Module.Category savedCategory = parseCategory(saved.selectedCategory);
        categoryBar.setSelectedCategory(savedCategory);
        moduleGrid.setCategory(savedCategory);

        activeView = parseView(saved.activeView);

        if (saved.settingsPanelVisible && activeView == ActiveView.MODULES) {
            Module savedModule = GuiStateManager.findModuleByName(saved.settingsModuleName);
            if (savedModule != null) {
                settingsPanel.open(savedModule, (int) x, (int) y, (int) PANEL_W, (int) PANEL_H);
            } else {
                settingsPanel.close();
            }
        } else {
            settingsPanel.close();
        }

        saveGuiState();
    }

    private ActiveView parseView(String viewName) {
        if (viewName != null) {
            try {
                return ActiveView.valueOf(viewName);
            } catch (IllegalArgumentException ignored) {
            }
        }
        return ActiveView.MODULES;
    }

    private Module.Category parseCategory(String categoryName) {
        if (categoryName != null) {
            try {
                return Module.Category.valueOf(categoryName);
            } catch (IllegalArgumentException ignored) {
            }
        }
        return Module.Category.VISUALS;
    }

    private void saveGuiState() {
        GuiStateSync.save(activeView, categoryBar.getSelectedCategory(), settingsPanel);
    }

    private void applyTransform(MatrixStack matrices, float scale, float offY) {
        matrices.translate(x + PANEL_W / 2f, y + PANEL_H / 2f + offY, 0);
        matrices.scale(scale, scale, 1f);
        matrices.translate(-(x + PANEL_W / 2f), -(y + PANEL_H / 2f), 0);
    }

    private boolean isInside(double mx, double my, float rx, float ry, float w, float h) {
        return mx >= rx && mx <= rx + w && my >= ry && my <= ry + h;
    }

    private boolean isSubViewCloseHovered(double mx, double my) {
        if (activeView == ActiveView.MODULES) return false;
        float btnSize = 18f;
        float btnX = x + PANEL_W - btnSize - 6f;
        float btnY = y + 3.5f;
        return isInside(mx, my, btnX, btnY, btnSize, btnSize);
    }

    @Override
    public boolean isCursorHovering(double mouseX, double mouseY) {
        if (isSubViewCloseHovered(mouseX, mouseY)) return true;
        if (settingsPanel.isVisible() && activeView == ActiveView.MODULES
                && settingsPanel.isCloseHovered(mouseX, mouseY)) return true;
        return false;
    }

    private boolean isOnHeaderHandle(double mx, double my) {
        float lineY = y + HEADER_LINE_Y;
        float lineX = x + HEADER_LINE_INSET;
        float lineW = PANEL_W - HEADER_LINE_INSET * 2f;

        float handleCenterY = Math.round(lineY);

        float handleX = lineX + lineW * headerGradientPos - HEADER_HANDLE_SIZE / 2f;
        float handleY = handleCenterY - HEADER_HANDLE_SIZE / 2f;

        return isInside(mx, my,
                handleX - 2f,
                handleY - 2f,
                HEADER_HANDLE_SIZE + 4f,
                HEADER_HANDLE_SIZE + 4f);
    }

    private void updateHeaderHandle(double mouseX) {
        float lineX = x + HEADER_LINE_INSET;
        float lineW = PANEL_W - HEADER_LINE_INSET * 2f;
        headerGradientPos = MathHelper.clamp((float) ((mouseX - lineX) / lineW), 0f, 1f);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void resize(net.minecraft.client.MinecraftClient client, int width, int height) {
        super.resize(client, width, height);
        clampPanelToScreen();
        if (settingsPanel.isVisible() && activeView == ActiveView.MODULES) {
            settingsPanel.alignToGui((int) x, (int) y, (int) PANEL_W, (int) PANEL_H);
        }
    }

    @Override
    public void close() {
        saveGuiState();
        super.close();
    }

    private void clampPanelToScreen() {
        float margin = 8f;
        float maxX = Math.max(margin, width - PANEL_W - margin);
        float maxY = Math.max(margin, height - PANEL_H - margin);
        x = MathHelper.clamp(x, margin, maxX);
        y = MathHelper.clamp(y, margin, maxY);
    }
}
