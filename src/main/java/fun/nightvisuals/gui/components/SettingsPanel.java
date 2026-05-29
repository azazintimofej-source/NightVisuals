package fun.nightvisuals.gui.components;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.client.util.CursorManager;
import fun.nightvisuals.gui.HudSettingsOverlay;
import fun.nightvisuals.gui.components.impl.*;
import fun.nightvisuals.gui.layout.LayoutManager;
import fun.nightvisuals.gui.utils.GuiScrollHelper;
import fun.nightvisuals.gui.utils.GuiStyle;
import fun.nightvisuals.gui.utils.GuiTextHelper;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.animation.AnimationUtils;
import fun.nightvisuals.render.color.ColorUtils;
import fun.nightvisuals.render.core.RenderContext;
import fun.nightvisuals.render.shader.ShaderRenderer;
import fun.nightvisuals.settings.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

import static fun.nightvisuals.render.font.UIFont.fontNormal;
import static fun.nightvisuals.render.font.UIFont.fontSmall;

public class SettingsPanel {
    private static final int POINTER_LEFT = 1;
    private static final int POINTER_RIGHT = 2;
    private static final int POINTER_TOP = 3;
    private static final int POINTER_BOTTOM = 4;
    private static final int PANEL_WIDTH = 146;
    private static final int FLOATING_PANEL_WIDTH = 124;
    private static final int PANEL_GAP = 14;
    private static final int FLOATING_MIN_WIDTH = 96;
    private static final int FLOATING_MIN_HEIGHT = 96;
    private static final int FLOATING_HARD_MIN_WIDTH = 72;
    private static final int FLOATING_HARD_MIN_HEIGHT = 72;
    private static final float HEADER_H = 28f;
    private static final float BODY_PAD = 10f;
    private static final float SCROLL_STEP = 22f;
    private static final float SCROLLBAR_PAD = 8f;
    private Module selectedModule;
    private int x, y, width = PANEL_WIDTH, height;
    private boolean visible = false;

    private final AnimationUtils.Spring openAnim = new AnimationUtils.Spring(120f, 16f);
    private final LayoutManager layoutManager = new LayoutManager(10);
    private final Map<Setting<?>, AnimationUtils.Spring> settingAnims = new HashMap<>();
    private float scrollY = 0;
    private float targetScroll = 0;
    private float maxScroll = 0;
    private boolean active = false;
    private boolean draggingScrollbar = false;
    private float scrollbarDragOffset = 0f;
    private boolean floatingMode = false;
    private int floatingPointerSide = 0;
    private float floatingOriginX = 0f;
    private float floatingOriginY = 0f;
    private float floatingClickX = 0f;
    private float floatingClickY = 0f;
    private float floatingClickRatioX = 0.5f;
    private float floatingClickRatioY = 0.5f;
    private float animatedX = 0f;
    private float animatedY = 0f;
    private int floatingAnchorX = Integer.MIN_VALUE;
    private int floatingAnchorY = Integer.MIN_VALUE;
    private int floatingAnchorW = Integer.MIN_VALUE;
    private int floatingAnchorH = Integer.MIN_VALUE;

    private float getRenderX() {
        return floatingMode ? animatedX : x;
    }

    private float getRenderY() {
        return floatingMode ? animatedY : y;
    }

    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        MatrixStack matrices = context.getMatrices();

        openAnim.setTarget(visible ? 1.0f : 0.0f);
        openAnim.update();

        float anim = openAnim.getSmoothValue();
        if (anim < 0.01f) return;
        if (selectedModule == null) return;

        clampToScreen();
        if (draggingScrollbar && maxScroll > 0.5f) {
            targetScroll = getScrollFromThumb(mouseY - y - scrollbarDragOffset);
        }

        boolean isLight = fun.nightvisuals.module.render.ClientColor.isWhiteTheme();
        int textColor = GuiStyle.text();
        int alpha = (int) (anim * 255);

        scrollY = GuiScrollHelper.smooth(scrollY, targetScroll, 0.22f);

        if (floatingMode) {
            animatedX = MathHelper.lerp(0.2f, animatedX, x);
            animatedY = MathHelper.lerp(0.2f, animatedY, y);
        } else {
            animatedX = x + (8 * (1 - anim));
            animatedY = y;
        }

        float panelRenderX = animatedX;
        float panelRenderY = animatedY;
        float panelScale = floatingMode ? (0.92f + anim * 0.08f) : 1.0f;

        matrices.push();
        matrices.translate(panelRenderX, panelRenderY, 0);
        if (floatingMode) {
            matrices.translate(width * 0.5f, height * 0.5f, 0);
            matrices.scale(panelScale, panelScale, 1f);
            matrices.translate(-(width * 0.5f), -(height * 0.5f), 0);
        }

        boolean needRebuild = false;
        for (Setting<?> setting : selectedModule.getSettings()) {
            AnimationUtils.Spring sa = settingAnims.computeIfAbsent(setting, k -> new AnimationUtils.Spring(200f, 20f));
            sa.setTarget(setting.isVisible() ? 1f : 0f);
            float prev = sa.getValue();
            sa.update();
            if ((prev < 0.5f && sa.getValue() >= 0.5f) || (prev >= 0.5f && sa.getValue() < 0.5f)) {
                needRebuild = true;
            }
        }

        if (needRebuild || (layoutManager.getChildren().isEmpty() && selectedModule.getSettings().stream().anyMatch(Setting::isVisible))) {
            rebuild();
        }

        drawPanelShell(context, anim);
        drawPanelChrome(context, anim);
        if (floatingMode) {
            drawFloatingPointer(matrices, anim, panelRenderX, panelRenderY);
        }

        if (fontNormal != null) {
            String title = selectedModule.getName();
            float baseScale = 0.78f;
            float textW = fontNormal.getWidth(title);
            float maxTitleW = width - 48;
            float finalScale = Math.min(baseScale, maxTitleW / textW);
            float headerHeight = HEADER_H;

            GuiTextHelper.drawLeft(context, fontNormal, title, 12f, headerHeight / 2f + 0.5f, finalScale, (alpha << 24) | (textColor & 0xFFFFFF));

            drawCloseButton(context, mouseX - x, mouseY - y, alpha, headerHeight);;
        }

        float scissorX = panelRenderX + BODY_PAD;
        float scissorY = panelRenderY + HEADER_H + 8f;
        float scissorW = width - BODY_PAD * 2f - (maxScroll > 0 ? SCROLLBAR_PAD : 0f);
        float scissorH = height - HEADER_H - 16f;

        Render.beginScissor(scissorX, scissorY, scissorW, scissorH);
        layoutManager.updatePositions(BODY_PAD, HEADER_H + 10f - scrollY);

        ModeComponent activeModeComp = null;
        MultiBooleanComponent activeMultiComp = null;

        for (Component component : layoutManager.getChildren()) {
            component.setViewport(HEADER_H + 8f, height - 8f);
            component.setScreenPos(panelRenderX + component.x, panelRenderY + component.y);
            if (component instanceof ModeComponent mc && mc.getSetting().isOpened()) {
                activeModeComp = mc;
            }
            if (component instanceof MultiBooleanComponent mbc && mbc.getSetting().isOpened()) {
                activeMultiComp = mbc;
            }
            component.render(context, mouseX - x, mouseY - y, delta, alpha, isLight);
        }

        if (!layoutManager.getChildren().isEmpty()) {
            Component last = layoutManager.getChildren().get(layoutManager.getChildren().size() - 1);
            maxScroll = Math.max(0, (last.y + last.height + scrollY) - (height - 10));
            targetScroll = Math.min(targetScroll, maxScroll);
        }
        Render.endScissor();

        drawScrollbar(context, alpha, anim);

        if (activeModeComp != null) {
            activeModeComp.renderOnlyDropdown(context, mouseX - x, mouseY - y, delta, alpha, isLight);
        }
        if (activeMultiComp != null) {
            activeMultiComp.renderOnlyDropdown(context, mouseX - x, mouseY - y, delta, alpha, isLight);
        }

        matrices.pop();
    }

    private void drawCloseButton(DrawContext context, int mouseX, int mouseY, int alpha, float headerHeight) {
        if (!visible) {
            HudSettingsOverlay.updateCloseHovered(false);
            return;
        }
        if (fontSmall == null) return;
        MatrixStack matrices = context.getMatrices();
        String icon = "x";
        float scale = 0.9f;
        int btnX = width - 22;
        float iconY = (headerHeight / 2f) - (fontSmall.getHeight() * scale / 2f);

        boolean hovered = mouseX >= btnX - 4 && mouseX <= btnX + 14
                && mouseY >= 4 && mouseY <= headerHeight - 4;

        if (floatingMode) {
            HudSettingsOverlay.updateCloseHovered(hovered);
            if (hovered) {
                CursorManager.forceHand();
            }
        }

        int color = hovered ? ClientColor.getErrorColor() : GuiStyle.textMuted();
        matrices.push();
        matrices.translate(btnX - 1, iconY - 0.5f, 0);
        matrices.scale(scale, scale, 1);
        fontSmall.draw(context, icon, 0, 0, (alpha << 24) | (color & 0xFFFFFF));
        matrices.pop();
    }

    private void drawPanelShell(DrawContext context, float alpha) {
        RenderContext ctx = Render.ctx(context);
        int a = (int) (alpha * 255f);
        ShaderRenderer.drawRounded(ctx, 0f, 0f, width, height, 13f, ColorUtils.withAlpha(ClientColor.getPanelColor(), a));
        ShaderRenderer.drawRoundedWithBorder(ctx, 0f, 0f, width, height, 13f, ColorUtils.TRANSPARENT, 1f,
                ColorUtils.withAlpha(ClientColor.getBorderColor(), (int) (a * 0.38f)));
    }

    private void drawPanelChrome(DrawContext context, float alpha) {
        RenderContext ctx = Render.ctx(context);
        int left = ColorUtils.withAlpha(GuiStyle.accent(), (int) (alpha * 160f));
        int right = ColorUtils.withAlpha(ColorUtils.lerp(GuiStyle.accent(), ClientColor.getHeaderDimColor(), 0.55f), (int) (alpha * 72f));
        ShaderRenderer.drawRoundedHorizontalGradient(ctx, 12f, HEADER_H, width - 24f, 1.1f, 0.6f, left, right);
    }

    private void drawFloatingPointer(MatrixStack matrices, float alpha, float panelRenderX, float panelRenderY) {
        if (floatingPointerSide == 0) return;

        int borderColor = Render.reAlpha(ClientColor.getBorderColor(), alpha * 0.85f);
        int bgColor = Render.reAlpha(ClientColor.getPanelColor(), alpha * 0.96f);
        float halfH = 5.0f;

        if (floatingPointerSide == POINTER_LEFT || floatingPointerSide == POINTER_RIGHT) {
            float centerY = MathHelper.clamp(floatingClickY - panelRenderY, 16f, height - 16f);
            float baseX = floatingPointerSide == POINTER_LEFT ? -1.0f : width + 1.0f;
            float tipX = floatingPointerSide == POINTER_LEFT ? -8.0f : width + 8.0f;
            drawTriangle(matrices, baseX, centerY - halfH - 0.8f, baseX, centerY + halfH + 0.8f, tipX, centerY, borderColor);
            drawTriangle(matrices, baseX, centerY - halfH, baseX, centerY + halfH, tipX + (floatingPointerSide == POINTER_LEFT ? 1.0f : -1.0f), centerY, bgColor);
        } else if (floatingPointerSide == POINTER_TOP || floatingPointerSide == POINTER_BOTTOM) {
            float centerX = MathHelper.clamp(floatingClickX - panelRenderX, 16f, width - 16f);
            float baseY = floatingPointerSide == POINTER_TOP ? -1.0f : height + 1.0f;
            float tipY = floatingPointerSide == POINTER_TOP ? -8.0f : height + 8.0f;
            drawTriangle(matrices, centerX - halfH - 0.8f, baseY, centerX + halfH + 0.8f, baseY, centerX, tipY, borderColor);
            drawTriangle(matrices, centerX - halfH, baseY, centerX + halfH, baseY, centerX, tipY + (floatingPointerSide == POINTER_TOP ? 1.0f : -1.0f), bgColor);
        }
    }

    private void drawTriangle(MatrixStack matrices, float x1, float y1, float x2, float y2, float x3, float y3, int color) {
        float a = ((color >> 24) & 255) / 255f;
        float r = ((color >> 16) & 255) / 255f;
        float g = ((color >> 8) & 255) / 255f;
        float b = (color & 255) / 255f;
        Matrix4f matrix = matrices.peek().getPositionMatrix();

        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.setShader(net.minecraft.client.gl.ShaderProgramKeys.POSITION_COLOR);

        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
        buf.vertex(matrix, x1, y1, 0).color(r, g, b, a);
        buf.vertex(matrix, x2, y2, 0).color(r, g, b, a);
        buf.vertex(matrix, x3, y3, 0).color(r, g, b, a);
        BufferRenderer.drawWithGlobalProgram(buf.end());

        RenderSystem.enableCull();
    }

    private void drawScrollbar(DrawContext context, int alpha, float anim) {
        if (maxScroll <= 0.5f) return;

        float viewportH = getViewportHeight();
        float trackH = getScrollbarTrackHeight();
        float trackX = getScrollbarX();
        float trackY = getScrollbarTrackY();
        float thumbH = getScrollbarThumbHeight();
        float thumbY = getScrollbarThumbY();

        Render.roundedRect(context, trackX, trackY, 2f, trackH, 1f, Render.reAlpha(ClientColor.getSeparatorColor(), anim * 0.55f));
        Render.roundedRect(context, trackX, thumbY, 2f, thumbH, 1f,
                Render.reAlpha(GuiStyle.accent(), anim * (alpha / 255f) * (draggingScrollbar ? 0.95f : 0.75f)));
    }

    private float getViewportHeight() {
        return height - HEADER_H - 16f;
    }

    private float getScrollbarTrackHeight() {
        return getViewportHeight() - 6f;
    }

    private float getScrollbarX() {
        return width - 8f;
    }

    private float getScrollbarTrackY() {
        return HEADER_H + 11f;
    }

    private float getScrollbarThumbHeight() {
        float viewportH = getViewportHeight();
        float trackH = getScrollbarTrackHeight();
        return Math.max(22f, trackH * (viewportH / (viewportH + maxScroll)));
    }

    private float getScrollbarThumbY() {
        float trackY = getScrollbarTrackY();
        float trackH = getScrollbarTrackHeight();
        float thumbH = getScrollbarThumbHeight();
        float travel = Math.max(1f, trackH - thumbH);
        float progress = maxScroll <= 0 ? 0f : scrollY / maxScroll;
        return trackY + travel * progress;
    }

    private float getScrollFromThumb(double localThumbY) {
        float trackY = getScrollbarTrackY();
        float thumbH = getScrollbarThumbHeight();
        float travel = Math.max(1f, getScrollbarTrackHeight() - thumbH);
        float clamped = (float) Math.max(trackY, Math.min(trackY + travel, localThumbY));
        float progress = (clamped - trackY) / travel;
        return progress * maxScroll;
    }

    private void rebuild() {
        layoutManager.clear();
        if (selectedModule == null) return;
        float compWidth = width - 20 - SCROLLBAR_PAD;

        if (floatingMode) {
            layoutManager.add(new ToggleModuleComponent(selectedModule, compWidth));
        }

        for (Setting<?> setting : selectedModule.getSettings()) {
            if (!setting.isVisible()) continue;

            if (setting instanceof BooleanSetting) layoutManager.add(new BooleanComponent((BooleanSetting) setting, compWidth));
            else if (setting instanceof NumberSetting) layoutManager.add(new NumberComponent((NumberSetting) setting, compWidth));
            else if (setting instanceof SizeSetting) layoutManager.add(new SizeComponent((SizeSetting) setting, compWidth));
            else if (setting instanceof ModeSetting) layoutManager.add(new ModeComponent((ModeSetting) setting, compWidth));
            else if (setting instanceof ColorSetting) layoutManager.add(new ColorComponent((ColorSetting) setting, compWidth));
            else if (setting instanceof KeybindSetting) layoutManager.add(new KeybindComponent((KeybindSetting) setting, compWidth));
            else if (setting instanceof MultiBooleanSetting) layoutManager.add(new MultiBooleanComponent((MultiBooleanSetting) setting, compWidth));
            else if (setting instanceof StringSetting) layoutManager.add(new StringComponent((StringSetting) setting, compWidth));
            else if (setting instanceof ListSetting) layoutManager.add(new ListComponent((ListSetting) setting, compWidth));
        }
        layoutManager.add(new BindComponent(selectedModule, compWidth));
    }

    public void open(Module module, int guiX, int guiY, int guiW, int guiH) {
        this.width = PANEL_WIDTH;
        if (selectedModule != module) {
            selectedModule = module;
            settingAnims.clear();
            rebuild();
        }

        int targetX = guiX + guiW + PANEL_GAP;
        int screenW = net.minecraft.client.MinecraftClient.getInstance().getWindow().getScaledWidth();

        if (targetX + width > screenW) {
            targetX = guiX - width - PANEL_GAP;
        }

        this.x = targetX;
        this.y = guiY;
        this.animatedX = this.x;
        this.animatedY = this.y;
        this.height = guiH;
        this.visible = true;
        this.scrollY = 0;
        this.targetScroll = 0;
        this.maxScroll = 0;
        this.active = true;
        this.floatingMode = false;
        this.floatingPointerSide = 0;
        clampToScreen();
    }

    public void openFloating(Module module, int anchorX, int anchorY, int anchorW, int anchorH, int clickX, int clickY, int screenHeight) {
        this.width = FLOATING_PANEL_WIDTH;
        this.floatingMode = true;
        if (selectedModule != module) {
            selectedModule = module;
            settingAnims.clear();
        }
        rebuild();
        positionFloating(anchorX, anchorY, anchorW, anchorH, clickX, clickY, screenHeight, true);
        this.visible = true;
        this.scrollY = 0;
        this.targetScroll = 0;
        this.maxScroll = 0;
        this.draggingScrollbar = false;
        this.active = true;
        this.animatedX = this.floatingOriginX;
        this.animatedY = this.floatingOriginY;
        this.openAnim.setValue(0f);
        this.openAnim.setTarget(1f);
        clampToScreen();
    }

    public void refreshFloatingAnchor(int anchorX, int anchorY, int anchorW, int anchorH, int clickX, int clickY, int screenHeight) {
        if (!visible || !floatingMode) return;
        int derivedClickX = anchorX + Math.round(anchorW * floatingClickRatioX);
        int derivedClickY = anchorY + Math.round(anchorH * floatingClickRatioY);
        if (anchorX == floatingAnchorX && anchorY == floatingAnchorY
                && anchorW == floatingAnchorW && anchorH == floatingAnchorH) {
            return;
        }
        positionFloating(anchorX, anchorY, anchorW, anchorH, derivedClickX, derivedClickY, screenHeight, false);
    }

    private void positionFloating(int anchorX, int anchorY, int anchorW, int anchorH, int clickX, int clickY, int screenHeight, boolean retriggerAnimation) {
        this.floatingAnchorX = anchorX;
        this.floatingAnchorY = anchorY;
        this.floatingAnchorW = anchorW;
        this.floatingAnchorH = anchorH;
        this.floatingClickRatioX = anchorW <= 0 ? 0.5f : MathHelper.clamp((clickX - anchorX) / (float) anchorW, 0f, 1f);
        this.floatingClickRatioY = anchorH <= 0 ? 0.5f : MathHelper.clamp((clickY - anchorY) / (float) anchorH, 0f, 1f);

        int screenW = net.minecraft.client.MinecraftClient.getInstance().getWindow().getScaledWidth();
        int visibleSettings = 0;
        for (Setting<?> setting : selectedModule.getSettings()) {
            if (setting.isVisible()) {
                visibleSettings++;
            }
        }

        int contentHeight = 54 + (visibleSettings * 22) + 30;
        int desiredHeight = Math.max(112, Math.min(176, Math.min(contentHeight, screenHeight - 16)));
        int previousWidth = this.width;

        int freeLeft = Math.max(0, anchorX - PANEL_GAP - 6);
        int freeRight = Math.max(0, screenW - (anchorX + anchorW) - PANEL_GAP - 6);
        int freeTop = Math.max(0, anchorY - PANEL_GAP - 6);
        int freeBottom = Math.max(0, screenHeight - (anchorY + anchorH) - PANEL_GAP - 6);

        int preferredSide = resolveFloatingSide(anchorX, anchorY, anchorW, anchorH, clickX, clickY, freeLeft, freeRight, freeTop, freeBottom);

        int targetX;
        int targetY;
        int chosenSide;
        int availableWidth;
        int availableHeight;
        if (preferredSide == POINTER_LEFT) {
            availableWidth = freeLeft;
            availableHeight = screenHeight - 12;
            this.width = resolveFloatingSize(FLOATING_PANEL_WIDTH, availableWidth, FLOATING_MIN_WIDTH, FLOATING_HARD_MIN_WIDTH);
            this.height = resolveFloatingSize(desiredHeight, availableHeight, FLOATING_MIN_HEIGHT, FLOATING_HARD_MIN_HEIGHT);
            targetX = anchorX - width - PANEL_GAP;
            targetY = clickY - height / 2;
            chosenSide = POINTER_RIGHT;
        } else if (preferredSide == POINTER_TOP) {
            availableHeight = freeTop;
            availableWidth = screenW - 12;
            this.height = resolveFloatingSize(desiredHeight, availableHeight, FLOATING_MIN_HEIGHT, FLOATING_HARD_MIN_HEIGHT);
            this.width = resolveFloatingSize(FLOATING_PANEL_WIDTH, availableWidth, FLOATING_MIN_WIDTH, FLOATING_HARD_MIN_WIDTH);
            targetX = clickX - width / 2;
            targetY = anchorY - height - PANEL_GAP;
            chosenSide = POINTER_BOTTOM;
        } else if (preferredSide == POINTER_BOTTOM) {
            availableHeight = freeBottom;
            availableWidth = screenW - 12;
            this.height = resolveFloatingSize(desiredHeight, availableHeight, FLOATING_MIN_HEIGHT, FLOATING_HARD_MIN_HEIGHT);
            this.width = resolveFloatingSize(FLOATING_PANEL_WIDTH, availableWidth, FLOATING_MIN_WIDTH, FLOATING_HARD_MIN_WIDTH);
            targetX = clickX - width / 2;
            targetY = anchorY + anchorH + PANEL_GAP;
            chosenSide = POINTER_TOP;
        } else {
            availableWidth = freeRight;
            availableHeight = screenHeight - 12;
            this.width = resolveFloatingSize(FLOATING_PANEL_WIDTH, availableWidth, FLOATING_MIN_WIDTH, FLOATING_HARD_MIN_WIDTH);
            this.height = resolveFloatingSize(desiredHeight, availableHeight, FLOATING_MIN_HEIGHT, FLOATING_HARD_MIN_HEIGHT);
            targetX = anchorX + anchorW + PANEL_GAP;
            targetY = clickY - height / 2;
            chosenSide = POINTER_LEFT;
        }

        if (this.width != previousWidth) {
            rebuild();
        }

        this.floatingPointerSide = chosenSide;
        this.x = MathHelper.clamp(targetX, 6, screenW - width - 6);
        this.y = MathHelper.clamp(targetY, 6, screenHeight - height - 6);
        this.floatingClickX = clickX;
        this.floatingClickY = clickY;
        this.floatingMode = true;
        if (retriggerAnimation) {
            if (floatingPointerSide == POINTER_LEFT) {
                this.floatingOriginX = clickX + 10f;
                this.floatingOriginY = clickY - Math.min(26f, height * 0.18f);
            } else if (floatingPointerSide == POINTER_RIGHT) {
                this.floatingOriginX = clickX - width - 10f;
                this.floatingOriginY = clickY - Math.min(26f, height * 0.18f);
            } else if (floatingPointerSide == POINTER_TOP) {
                this.floatingOriginX = clickX - width * 0.5f;
                this.floatingOriginY = clickY + 10f;
            } else {
                this.floatingOriginX = clickX - width * 0.5f;
                this.floatingOriginY = clickY - height - 10f;
            }
            this.openAnim.setValue(0f);
            this.openAnim.setTarget(1f);
            this.animatedX = this.floatingOriginX;
            this.animatedY = this.floatingOriginY;
        }
    }

    private int resolveFloatingSide(int anchorX, int anchorY, int anchorW, int anchorH, int clickX, int clickY,
                                    int freeLeft, int freeRight, int freeTop, int freeBottom) {
        int distLeft = Math.max(0, clickX - anchorX);
        int distRight = Math.max(0, (anchorX + anchorW) - clickX);
        int distTop = Math.max(0, clickY - anchorY);
        int distBottom = Math.max(0, (anchorY + anchorH) - clickY);

        int[] preferredOrder = new int[] {
                POINTER_RIGHT,
                POINTER_LEFT,
                POINTER_TOP,
                POINTER_BOTTOM
        };
        int[] preferredDistance = new int[] {
                distRight,
                distLeft,
                distTop,
                distBottom
        };

        for (int i = 0; i < preferredOrder.length - 1; i++) {
            for (int j = i + 1; j < preferredOrder.length; j++) {
                if (preferredDistance[j] < preferredDistance[i]) {
                    int sideSwap = preferredOrder[i];
                    preferredOrder[i] = preferredOrder[j];
                    preferredOrder[j] = sideSwap;

                    int distSwap = preferredDistance[i];
                    preferredDistance[i] = preferredDistance[j];
                    preferredDistance[j] = distSwap;
                }
            }
        }

        for (int side : preferredOrder) {
            if (hasEnoughFloatingSpace(side, freeLeft, freeRight, freeTop, freeBottom)) {
                return side;
            }
        }

        int horizontalBest = Math.max(freeLeft, freeRight);
        int verticalBest = Math.max(freeTop, freeBottom);
        if (verticalBest > horizontalBest) {
            return freeBottom >= freeTop ? POINTER_BOTTOM : POINTER_TOP;
        }
        return freeRight >= freeLeft ? POINTER_RIGHT : POINTER_LEFT;
    }

    private boolean hasEnoughFloatingSpace(int side, int freeLeft, int freeRight, int freeTop, int freeBottom) {
        return switch (side) {
            case POINTER_LEFT -> freeLeft >= FLOATING_HARD_MIN_WIDTH;
            case POINTER_RIGHT -> freeRight >= FLOATING_HARD_MIN_WIDTH;
            case POINTER_TOP -> freeTop >= FLOATING_HARD_MIN_HEIGHT;
            case POINTER_BOTTOM -> freeBottom >= FLOATING_HARD_MIN_HEIGHT;
            default -> false;
        };
    }

    private int resolveFloatingSize(int desired, int available, int softMin, int hardMin) {
        if (available <= 0) {
            return hardMin;
        }
        if (available < softMin) {
            return Math.max(Math.min(hardMin, available), 1);
        }
        return Math.min(desired, available);
    }

    public void alignToGui(int guiX, int guiY, int guiW, int guiH) {
        if (!visible) return;

        int targetX = guiX + guiW + PANEL_GAP;
        int screenW = net.minecraft.client.MinecraftClient.getInstance().getWindow().getScaledWidth();

        if (targetX + width > screenW) {
            targetX = guiX - width - PANEL_GAP;
        }

        this.x = targetX;
        this.y = guiY;
        this.height = guiH;
        clampToScreen();
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!visible || selectedModule == null) return false;

        // Проверяем, есть ли активный открытый дропдаун (любого типа)
        Setting<?> activeOpened = SettingManager.getActiveOpened();
        if (activeOpened != null) {
            // Пытаемся передать клик в компонент активного дропдауна
            for (Component component : layoutManager.getChildren()) {
                if (component instanceof ModeComponent mc && mc.getSetting() == activeOpened) {
                    if (mc.mouseClicked(mouseX - x, mouseY - y, button)) return true;
                }
                if (component instanceof MultiBooleanComponent mbc && mbc.getSetting() == activeOpened) {
                    if (mbc.mouseClicked(mouseX - x, mouseY - y, button)) return true;
                }
            }
            // Клик не попал в активный дропдаун — закрываем его
            activeOpened.closeDropdown();
            SettingManager.clearActive(activeOpened);
            return true;
        }

        float renderX = getRenderX();
        float renderY = getRenderY();
        if (isInside(mouseX, mouseY, renderX + width - 26, renderY + 4, 22, 22)) {
            if (floatingMode) {
                HudSettingsOverlay.close();
            } else {
                close();
            }
            return true;
        }
        if (button == 0 && maxScroll > 0.5f) {
            float thumbX = x + getScrollbarX() - 3f;
            float thumbY = y + getScrollbarThumbY();
            float thumbH = getScrollbarThumbHeight();
            if (isInside(mouseX, mouseY, thumbX, thumbY, 8f, thumbH)) {
                draggingScrollbar = true;
                scrollbarDragOffset = (float) (mouseY - thumbY);
                return true;
            }
            float trackX = x + getScrollbarX() - 4f;
            float trackY = y + getScrollbarTrackY();
            if (isInside(mouseX, mouseY, trackX, trackY, 10f, getScrollbarTrackHeight())) {
                targetScroll = getScrollFromThumb(mouseY - y - (getScrollbarThumbHeight() * 0.5f));
                return true;
            }
        }

        if (!isMouseInViewport(mouseX, mouseY)) return false;

        for (Component component : layoutManager.getChildren()) {
            if (component.mouseClicked(mouseX - x, mouseY - y, button)) return true;
        }
        return isInside(mouseX, mouseY, x, y, width, height);
    }

    public void mouseReleased(double mouseX, double mouseY, int button) {
        if (!visible) return;
        if (button == 0) draggingScrollbar = false;
        for (Component component : layoutManager.getChildren()) {
            component.mouseReleased(mouseX - x, mouseY - y, button);
        }
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (!visible) return false;
        if (!isMouseInViewport(mouseX, mouseY)) return false;
        for (Component component : layoutManager.getChildren()) {
            if (component.mouseDragged(mouseX - x, mouseY - y, button, deltaX, deltaY)) return true;
        }
        return false;
    }

    public void onKey(int key, int modifiers) {
        if (!visible) return;
        for (Component c : layoutManager.getChildren()) {
            if (c.onKey(key, modifiers)) return;
        }
    }

    public void onKeyReleased(int key) {
        if (!visible) return;
        for (Component c : layoutManager.getChildren()) {
            if (c.onKeyReleased(key)) return;
        }
    }

    public boolean onMouseScroll(double mouseX, double mouseY, double amount) {
        if (!visible || !isMouseInViewport(mouseX, mouseY)) return false;
        targetScroll = GuiScrollHelper.wheel(targetScroll, amount, SCROLL_STEP, 0f, maxScroll);
        return true;
    }

    public boolean isMouseOver(double mouseX, double mouseY) {
        return visible && isInside(mouseX, mouseY, getRenderX(), getRenderY(), width, height);
    }

    public boolean isCloseHovered(double mouseX, double mouseY) {
        if (!visible) return false;
        return isInside(mouseX, mouseY, x + width - 26, y + 4, 22, 22);
    }

    public void close() {
        visible = false; active = false; draggingScrollbar = false;
        floatingMode = false; floatingPointerSide = 0;
        floatingAnchorX = Integer.MIN_VALUE;
        floatingAnchorY = Integer.MIN_VALUE;
        floatingAnchorW = Integer.MIN_VALUE;
        floatingAnchorH = Integer.MIN_VALUE;
        animatedX = x;
        animatedY = y;

        // Закрываем любой активный дропдаун через единый менеджер
        Setting<?> activeOpened = SettingManager.getActiveOpened();
        if (activeOpened != null) {
            activeOpened.closeDropdown();
            SettingManager.clearActive(activeOpened);
        }
    }

    public boolean onChar(char c) {
        if (!visible || selectedModule == null) return false;
        for (Component component : layoutManager.getChildren()) {
            if (component.onChar(c)) return true;
        }
        return false;
    }

    public boolean isOpen() { return active && visible; }

    private void clampToScreen() {
        int screenW = net.minecraft.client.MinecraftClient.getInstance().getWindow().getScaledWidth();
        int screenH = net.minecraft.client.MinecraftClient.getInstance().getWindow().getScaledHeight();
        int min = 6;
        int maxX = Math.max(min, screenW - width - min);
        int maxY = Math.max(min, screenH - height - min);
        x = MathHelper.clamp(x, min, maxX);
        y = MathHelper.clamp(y, min, maxY);
    }

    private boolean isInside(double mx, double my, double x, double y, double w, double h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    public boolean isVisible() { return visible; }

    public Module getSelectedModule() {
        return selectedModule;
    }

    private boolean isMouseInViewport(double mouseX, double mouseY) {
        float mx = (float) (mouseX - x);
        float my = (float) (mouseY - y);
        float contentLeft = BODY_PAD;
        float contentTop = HEADER_H + 8f;
        float contentRight = width - BODY_PAD - (maxScroll > 0 ? SCROLLBAR_PAD : 0f);
        float contentBottom = height - 8f;
        return mx >= contentLeft && mx <= contentRight && my >= contentTop && my <= contentBottom;
    }
}
