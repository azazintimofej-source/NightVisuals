package fun.nightvisuals.config;

import fun.nightvisuals.gui.panel.SubPanel;
import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.render.animation.AnimationUtils;
import fun.nightvisuals.gui.utils.GuiScrollHelper;
import fun.nightvisuals.gui.utils.GuiStyle;
import fun.nightvisuals.gui.utils.GuiTextHelper;
import fun.nightvisuals.gui.utils.TextInput;
import fun.nightvisuals.notifications.NotificationManager;
import fun.nightvisuals.render.Render;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static fun.nightvisuals.render.font.UIFont.fontNormal;
import static fun.nightvisuals.render.font.UIFont.fontSmall;

public class ConfigPanel implements SubPanel {
    private final TextInput configInput = new TextInput("Название конфига...", TextInput.Filter.ASCII_ONLY);
    private final AnimationUtils.Spring panelOpenAnim = new AnimationUtils.Spring(120f, 16f);
    private final AnimationUtils.Spring confirmAnim = new AnimationUtils.Spring(130f, 17f);
    private final Map<String, AnimationUtils.Spring> rowAnimations = new HashMap<>();

    private float scrollY;
    private float targetScroll;
    private String pendingSaveConfig;

    private float panelX, panelY, panelW, panelH;

    private static final float HEADER_Y = 10f;
    private static final float INPUT_Y = 36f;
    private static final float INPUT_H = 18f;
    private static final float LIST_Y = 62f;
    private static final float LIST_PAD = 14f;
    private static final float ROW_H = 24f;
    private static final float ROW_GAP = 4f;
    private static final float BTN_H = 12f;
    private static final float BTN_RADIUS = 5f;

    private static final float LOAD_W = 52f;
    private static final float SAVE_W = 56f;
    private static final float DEL_W = 48f;
    private static final float BTN_GAP = 3f;
    private static final float CREATE_W = 62f;

    private String pendingLoadConfig;

    @Override
    public void resetAnim() {
        panelOpenAnim.setValue(0f);
        panelOpenAnim.setTarget(1f);
        confirmAnim.setValue(0f);
        scrollY = 0f;
        targetScroll = 0f;
        pendingSaveConfig = null;
        pendingLoadConfig = null;
        configInput.clear();
        configInput.setFocused(false);
    }

    @Override
    public void render(DrawContext context, float x, float y, float width, float height, int mouseX, int mouseY, float alpha) {
        MatrixStack matrices = context.getMatrices();
        panelX = x;
        panelY = y;
        panelW = width;
        panelH = height;

        panelOpenAnim.update();
        float anim = panelOpenAnim.getSmoothValue() * alpha;
        matrices.push();
        matrices.translate(0, (1f - anim) * 12f, 0);

        drawHeader(context, x, y, mouseX, mouseY, anim);
        drawList(context, x, y, width, height, mouseX, mouseY, anim);
        drawConfirmOverlay(context, x, y, width, height, mouseX, mouseY, anim);

        matrices.pop();
    }

    private void drawHeader(DrawContext context, float x, float y, int mouseX, int mouseY, float alpha) {
        MatrixStack matrices = context.getMatrices();
        GuiTextHelper.drawLeft(context, fontNormal, "Конфиги", x + LIST_PAD, y + HEADER_Y + 4f, 0.68f,
                Render.reAlpha(GuiStyle.text(), alpha));
        GuiTextHelper.drawLeft(context, fontSmall, "Сохранение и загрузка Ваших конфигураций", x + LIST_PAD, y + HEADER_Y + 14f, 0.55f,
                Render.reAlpha(GuiStyle.textMuted(), alpha));

        float inputX = x + LIST_PAD;
        float inputY = y + INPUT_Y;
        float inputW = panelW - LIST_PAD * 2 - CREATE_W - 6f;

        configInput.render(context, inputX, inputY, inputW, INPUT_H, alpha);

        float createX = inputX + inputW + 6f;
        boolean createHovered = isInside(mouseX, mouseY, createX, inputY, CREATE_W, INPUT_H);
        GuiStyle.accentButton(matrices, createX, inputY, CREATE_W, INPUT_H, 7f, createHovered, alpha);
        GuiTextHelper.drawCentered(context, fontSmall, "Создать", createX + CREATE_W / 2f, inputY + INPUT_H / 2f, 0.58f,
                Render.reAlpha(GuiStyle.accent(), alpha));
    }

    private void drawList(DrawContext context, float x, float y, float width, float height, int mouseX, int mouseY, float alpha) {
        MatrixStack matrices = context.getMatrices();
        List<String> configs = ConfigManager.getConfigList();
        float listY = y + LIST_Y;
        float viewportH = height - LIST_Y - 12f;
        float contentH = configs.size() * (ROW_H + ROW_GAP);
        float maxScroll = Math.max(0f, contentH - viewportH);
        targetScroll = MathHelper.clamp(targetScroll, -maxScroll, 0f);
        scrollY = GuiScrollHelper.smooth(scrollY, targetScroll, 0.18f);

        Render.beginScissor(x + LIST_PAD - 2f, listY, width - LIST_PAD * 2 + 4f, viewportH);

        for (int i = 0; i < configs.size(); i++) {
            String cfg = configs.get(i);
            float rowY = listY + i * (ROW_H + ROW_GAP) + scrollY;
            if (rowY + ROW_H < listY || rowY > listY + viewportH) continue;

            AnimationUtils.Spring rowAnim = rowAnimations.computeIfAbsent(cfg, key -> new AnimationUtils.Spring(130f, 17f));
            rowAnim.setTarget(1f);
            rowAnim.update();
            float rowAlpha = alpha * rowAnim.getSmoothValue();

            boolean selected = cfg.equals(ConfigManager.lastLoadedConfig);
            boolean hovered = isInside(mouseX, mouseY, x + LIST_PAD, rowY, width - LIST_PAD * 2, ROW_H)
                    && pendingSaveConfig == null
                    && pendingLoadConfig == null;

            GuiStyle.slot(matrices, x + LIST_PAD, rowY, width - LIST_PAD * 2, ROW_H, 7f, hovered || selected, rowAlpha);

            if (selected) {
                GuiStyle.accentPill(matrices, x + LIST_PAD + 3f, rowY + 5f, 2.5f, ROW_H - 10f, 1.2f, rowAlpha * 0.8f);
            }

            int textColor = selected ? GuiStyle.accent() : GuiStyle.text();
            GuiTextHelper.drawLeft(context, fontSmall, cfg, x + LIST_PAD + 10f, rowY + ROW_H / 2f, 0.68f,
                    Render.reAlpha(textColor, rowAlpha));

            float btnY = rowY + (ROW_H - BTN_H) / 2f;
            float btnX = x + width - LIST_PAD - 6f;

            btnX -= DEL_W;
            drawMiniButton(context, "Удалить", btnX, btnY, DEL_W, mouseX, mouseY, rowAlpha, true);

            btnX -= SAVE_W + BTN_GAP;
            drawMiniButton(context, "Сохранить", btnX, btnY, SAVE_W, mouseX, mouseY, rowAlpha, false);

            btnX -= LOAD_W + BTN_GAP;
            drawMiniButton(context, "Загрузить", btnX, btnY, LOAD_W, mouseX, mouseY, rowAlpha, false);
        }

        Render.endScissor();

        if (maxScroll > 0.5f) {
            float trackX = x + width - LIST_PAD + 2f;
            float trackY = listY + 2f;
            float trackH = viewportH - 4f;
            float thumbH = Math.max(18f, trackH * (viewportH / (viewportH + maxScroll)));
            float travel = Math.max(1f, trackH - thumbH);
            float progress = MathHelper.clamp(-scrollY / maxScroll, 0f, 1f);
            float thumbY = trackY + travel * progress;
            GuiStyle.thinScrollbar(matrices, trackX, trackY, trackH, thumbY, thumbH, alpha, false);
        }

        if (configs.isEmpty()) {
            GuiTextHelper.drawCentered(context, fontSmall, "Пока нет конфигов",
                    x + width / 2f, y + height / 2f + 10f, 0.7f,
                    Render.reAlpha(GuiStyle.textMuted(), alpha));
        }
    }

    private void drawMiniButton(DrawContext context, String label, float x, float y, float w,
                                int mouseX, int mouseY, float alpha, boolean destructive) {
        MatrixStack matrices = context.getMatrices();
        boolean hovered = isInside(mouseX, mouseY, x, y, w, BTN_H)
                && pendingSaveConfig == null
                && pendingLoadConfig == null;
        if (destructive) {
            GuiStyle.destructiveButton(matrices, x, y, w, BTN_H, BTN_RADIUS, hovered, alpha);
        } else {
            GuiStyle.ghostButton(matrices, x, y, w, BTN_H, BTN_RADIUS, hovered, alpha);
        }
        GuiTextHelper.drawCentered(context, fontSmall, label, x + w / 2f, y + BTN_H / 2f, 0.52f,
                Render.reAlpha(destructive ? ClientColor.getKnobColor() : GuiStyle.text(), alpha));
    }

    private void drawConfirmOverlay(DrawContext context, float x, float y, float w, float h, int mouseX, int mouseY, float alpha) {
        MatrixStack matrices = context.getMatrices();
        boolean active = pendingSaveConfig != null || pendingLoadConfig != null;
        confirmAnim.setTarget(active ? 1f : 0f);
        confirmAnim.update();
        float anim = confirmAnim.getSmoothValue() * alpha;
        if (anim < 0.01f) return;

        String configName = pendingSaveConfig != null ? pendingSaveConfig : pendingLoadConfig;
        String title = pendingSaveConfig != null ? "Сохранить конфиг?" : "Загрузить конфиг?";

        GuiStyle.overlay(matrices, x, y, w, h, anim * 0.85f);

        float boxW = 180f;
        float boxH = 68f;
        float boxX = x + (w - boxW) / 2f;
        float boxY = y + (h - boxH) / 2f;
        GuiStyle.floatingPanel(matrices, boxX, boxY, boxW, boxH, 10f, anim);

        GuiTextHelper.drawCentered(context, fontNormal, title, boxX + boxW / 2f, boxY + 14f, 0.68f,
                Render.reAlpha(GuiStyle.text(), anim));

        GuiTextHelper.drawCentered(context, fontSmall, configName, boxX + boxW / 2f, boxY + 32f, 0.58f,
                Render.reAlpha(GuiStyle.textMuted(), anim));

        float btnW = 56f;
        float gap = 8f;
        float totalButtonsWidth = btnW * 2 + gap;
        float btnStartX = boxX + (boxW - totalButtonsWidth) / 2f;
        float btnRowY = boxY + boxH - 22f;

        boolean yesHovered = isInside(mouseX, mouseY, btnStartX, btnRowY, btnW, 14f);
        GuiStyle.ghostButton(matrices, btnStartX, btnRowY, btnW, 14f, BTN_RADIUS, yesHovered, anim);
        GuiTextHelper.drawCentered(context, fontSmall, "Да", btnStartX + btnW / 2f, btnRowY + 7f, 0.52f,
                Render.reAlpha(GuiStyle.text(), anim));

        float noX = btnStartX + btnW + gap;
        boolean noHovered = isInside(mouseX, mouseY, noX, btnRowY, btnW, 14f);
        GuiStyle.ghostButton(matrices, noX, btnRowY, btnW, 14f, BTN_RADIUS, noHovered, anim);
        GuiTextHelper.drawCentered(context, fontSmall, "Нет", noX + btnW / 2f, btnRowY + 7f, 0.52f,
                Render.reAlpha(noHovered ? ClientColor.getKnobColor() : GuiStyle.text(), anim));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        float x = panelX;
        float y = panelY;
        float w = panelW;
        float h = panelH;

        if (pendingSaveConfig != null || pendingLoadConfig != null) {
            float boxW = 180f;
            float boxH = 68f;
            float boxX = x + (w - boxW) / 2f;
            float boxY = y + (h - boxH) / 2f;
            float btnW = 56f;
            float gap = 8f;
            float totalButtonsWidth = btnW * 2 + gap;
            float btnStartX = boxX + (boxW - totalButtonsWidth) / 2f;
            float btnRowY = boxY + boxH - 22f;

            if (isInside(mx, my, btnStartX, btnRowY, btnW, 14f)) {
                if (pendingSaveConfig != null) {
                    ConfigManager.saveConfig(pendingSaveConfig);
                    NotificationManager.show("Конфиг", pendingSaveConfig + " обновлён", NotificationManager.Type.SUCCESS);
                    pendingSaveConfig = null;
                } else {
                    ConfigManager.loadConfig(pendingLoadConfig);
                    NotificationManager.show("Конфиг", pendingLoadConfig + " загружен", NotificationManager.Type.INFO);
                    pendingLoadConfig = null;
                }
                return true;
            }
            float noX = btnStartX + btnW + gap;
            if (isInside(mx, my, noX, btnRowY, btnW, 14f)) {
                pendingSaveConfig = null;
                pendingLoadConfig = null;
                return true;
            }
            return true;
        }

        float inputX = x + LIST_PAD;
        float inputY = y + INPUT_Y;
        float inputW = panelW - LIST_PAD * 2 - CREATE_W - 6f;
        configInput.mouseClicked(mx, my, inputX, inputY, inputW, INPUT_H);

        float createX = inputX + inputW + 6f;
        if (isInside(mx, my, createX, inputY, CREATE_W, INPUT_H) && !configInput.getValue().isEmpty()) {
            String name = configInput.getValue();
            ConfigManager.saveConfig(name);
            NotificationManager.show("Конфиг", name + " создан", NotificationManager.Type.SUCCESS);
            configInput.clear();
            return true;
        }

        List<String> configs = ConfigManager.getConfigList();
        float listY = y + LIST_Y;
        for (int i = 0; i < configs.size(); i++) {
            float rowY = listY + i * (ROW_H + ROW_GAP) + scrollY;
            String cfg = configs.get(i);

            float btnY = rowY + (ROW_H - BTN_H) / 2f;
            float btnX = x + w - LIST_PAD;

            btnX -= DEL_W;
            if (isInside(mx, my, btnX, btnY, DEL_W, BTN_H)) {
                ConfigManager.deleteConfig(cfg);
                NotificationManager.show("Конфиг", cfg + " удалён", NotificationManager.Type.ERROR);
                return true;
            }

            btnX -= SAVE_W + BTN_GAP;
            if (isInside(mx, my, btnX, btnY, SAVE_W, BTN_H)) {
                pendingSaveConfig = cfg;
                return true;
            }

            btnX -= LOAD_W + BTN_GAP;
            if (isInside(mx, my, btnX, btnY, LOAD_W, BTN_H)) {
                pendingLoadConfig = cfg;
                return true;
            }
        }
        return isInside(mx, my, x, y, w, h);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            pendingSaveConfig = null;
            pendingLoadConfig = null;
            configInput.setFocused(false);
            return true;
        }

        if (configInput.isFocused()) {
            if (keyCode == GLFW.GLFW_KEY_ENTER && !configInput.getValue().isEmpty()) {
                String name = configInput.getValue();
                ConfigManager.saveConfig(name);
                NotificationManager.show("Конфиг", name + " создан", NotificationManager.Type.SUCCESS);
                configInput.clear();
                configInput.setFocused(false);
                return true;
            }

            configInput.keyPressed(keyCode, modifiers);
            return true;
        }
        return false;
    }

    @Override
    public boolean keyReleased(int keyCode) {
        return configInput.keyReleased(keyCode);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (configInput.isFocused() && chr != 8) {
            configInput.charTyped(chr);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        if (pendingSaveConfig == null && pendingLoadConfig == null && isInside(mx, my, panelX, panelY, panelW, panelH)) {
            float viewportH = panelH - LIST_Y - 12f;
            float contentH = ConfigManager.getConfigList().size() * (ROW_H + ROW_GAP);
            float maxScroll = Math.max(0f, contentH - viewportH);
            targetScroll = GuiScrollHelper.wheel(targetScroll, amount, 24f, -maxScroll, 0f);
            return true;
        }
        return false;
    }

    private boolean isInside(double mx, double my, float x, float y, float w, float h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
}


