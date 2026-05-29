package fun.nightvisuals.gui.components.impl;

import fun.nightvisuals.config.ConfigManager;
import fun.nightvisuals.gui.components.Component;
import fun.nightvisuals.gui.utils.GuiStyle;
import fun.nightvisuals.gui.utils.GuiTextHelper;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.animation.AnimationUtils;
import fun.nightvisuals.settings.ModeSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;

import static fun.nightvisuals.render.font.UIFont.fontSmall;

public class ModeComponent extends Component {
    private final ModeSetting setting;
    private final AnimationUtils.Spring openAnim = AnimationUtils.Spring.smooth();

    public ModeComponent(ModeSetting setting, float width) {
        super(width, 20);
        this.setting = setting;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta, int alpha, boolean isLight) {
        MatrixStack matrices = context.getMatrices();
        float a = alpha / 255f;
        boolean hovered = isInside(mouseX, mouseY, x, y, width, height);
        String currentMode = setting.getMode();
        float modeW = fontSmall.getWidth(currentMode) * 0.64f;
        float boxW = Math.max(48f, modeW + 18f);
        float boxX = x + width - boxW;
        drawHoverScrollingLabel(context, mouseX, mouseY, fontSmall, setting.getName(), x + 2f, y + 9.8f,
                Math.max(0f, boxX - x - 8f), 0.7f, Render.reAlpha(GuiStyle.text(), a));

        GuiStyle.ghostButton(matrices, boxX, y + 3f, boxW, 14f, 5f, hovered || setting.isOpened(), a);
        if (setting.isOpened()) {
            GuiStyle.accentPill(matrices, boxX + 1f, y + 4f, boxW - 2f, 12f, 4.5f, a * 0.22f);
        }

        int currentModeColor = setting.isOpened() ? GuiStyle.accent() : GuiStyle.text();
        GuiTextHelper.drawCentered(context, fontSmall, currentMode, boxX + (boxW - 10f) / 2f, y + 9.8f, 0.64f,
                Render.reAlpha(currentModeColor, a));
        GuiTextHelper.drawLeft(context, fontSmall, setting.isOpened() ? "^" : "v", boxX + boxW - 9f, y + 9.8f, 0.58f,
                Render.reAlpha(GuiStyle.textMuted(), a));

        openAnim.setTarget(setting.isOpened() ? 1.0f : 0.0f);
        openAnim.update();
    }

    public ModeSetting getSetting() {
        return setting;
    }

    public void renderOnlyDropdown(DrawContext context, int mouseX, int mouseY, float delta, int alpha, boolean isLight) {
        MatrixStack matrices = context.getMatrices();
        openAnim.setTarget(setting.isOpened() ? 1.0f : 0.0f);
        openAnim.update();
        float progress = openAnim.getSmoothValue();
        if (progress < 0.01f) return;

        matrices.push();
        matrices.translate(0, 0, 500);

        float a = (alpha / 255f) * progress;

        String[] modes = setting.getModes();
        float maxModeW = 0;
        for (String m : modes) {
            float mw = fontSmall.getWidth(m) * 0.75f;
            if (mw > maxModeW) maxModeW = mw;
        }

        float listW = Math.max(62, maxModeW + 18);
        float listX = x + width - listW;
        float itemH = 14;
        float totalH = (modes.length * itemH) + 8;
        float listY = getDropdownY(totalH);
        float originY = listY;

        matrices.push();
        matrices.translate(listX + listW / 2f, originY, 0);
        matrices.scale(1.0f, progress, 1.0f);
        matrices.translate(-(listX + listW / 2f), -originY, 0);

        GuiStyle.floatingPanel(matrices, listX, listY, listW, totalH, 6f, a);

        for (int i = 0; i < modes.length; i++) {
            float iy = listY + 4 + (i * itemH);
            boolean itemHovered = progress > 0.85f && isInside(mouseX, mouseY, listX, iy, listW, itemH);
            boolean selected = modes[i].equals(setting.getMode());
            GuiStyle.slot(matrices, listX + 3f, iy, listW - 6f, itemH - 1f, 4f, itemHovered || selected, a);
            int optionColor = selected ? GuiStyle.accent() : GuiStyle.text();
            GuiTextHelper.drawLeft(context, fontSmall, modes[i], listX + 8f, iy + 6.2f, 0.66f,
                    Render.reAlpha(optionColor, a));
        }

        matrices.pop();
        matrices.pop();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0 && button != 1) return false;

        if (setting.isOpened()) {
            String[] modes = setting.getModes();
            float maxModeW = 0;
            for (String m : modes) {
                float mw = fontSmall.getWidth(m) * 0.75f;
                if (mw > maxModeW) maxModeW = mw;
            }
            float listW = Math.max(62, maxModeW + 18);
            float listX = x + width - listW;
            float listY = getDropdownY((modes.length * 14f) + 8f);

            if (isInside(mouseX, mouseY, listX, listY, listW, (modes.length * 14) + 8)) {
                if (button == 0) {
                    for (int i = 0; i < modes.length; i++) {
                        float iy = listY + 4 + (i * 14);
                        if (isInside(mouseX, mouseY, listX + 3f, iy, listW - 6f, 13f)) {
                            setting.setMode(modes[i]);
                            ConfigManager.requestAutoSave();
                            setting.close();
                            return true;
                        }
                    }
                }
                setting.close();
                return true;
            }

            setting.close();
            return false;
        }

        float clickBoxW = Math.max(48f, fontSmall.getWidth(setting.getMode()) * 0.64f + 18f);
        float clickBoxX = x + width - clickBoxW;
        if (isInside(mouseX, mouseY, clickBoxX, y, clickBoxW, height)) {
            setting.toggleOpened();
            return true;
        }

        return false;
    }

    public boolean isInside(double mx, double my, float x, float y, float w, float h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private float getDropdownY(float listH) {
        float belowY = y + height + 2f;
        float aboveY = y - listH - 2f;
        float preferredY = (belowY + listH <= viewportBottom || aboveY < viewportTop) ? belowY : aboveY;
        float minY = viewportTop + 2f;
        float maxY = Math.max(minY, viewportBottom - listH - 2f);
        return Math.max(minY, Math.min(maxY, preferredY));
    }
}