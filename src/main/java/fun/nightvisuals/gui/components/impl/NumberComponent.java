package fun.nightvisuals.gui.components.impl;

import fun.nightvisuals.config.ConfigManager;
import fun.nightvisuals.gui.components.Component;
import fun.nightvisuals.gui.utils.*;
import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.animation.AnimationUtils;
import fun.nightvisuals.settings.NumberSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;

import static fun.nightvisuals.render.font.UIFont.fontSmall;

public class NumberComponent extends Component {
    private final NumberSetting setting;
    private boolean dragging = false;
    private boolean changedWhileDragging = false;

    private float visualPercent = 0f;
    private final AnimationUtils.Spring hoverAnim = new AnimationUtils.Spring(120f, 16f);

    public NumberComponent(NumberSetting setting, float width) {
        super(width, 30);
        this.setting = setting;

        double diff = setting.getMax() - setting.getMin();
        this.visualPercent = (float) ((setting.getValue() - setting.getMin()) / diff);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta, int alpha, boolean isLight) {
        float pAlpha = alpha / 255f;
        boolean hovered = isInside(mouseX, mouseY, x, y, width, height);
        hoverAnim.setTarget(hovered || dragging ? 1f : 0f);
        hoverAnim.update();
        double diff = setting.getMax() - setting.getMin();
        float targetPercent = (float) ((setting.getValue() - setting.getMin()) / diff);

        visualPercent = MathHelper.lerp(0.2f, visualPercent, targetPercent);

        int labelColor = GuiStyle.text();
        int valueColor = GuiStyle.textMuted();

        String valText = String.format("%.1f", setting.getValue());
        float valW = fontSmall.getWidth(valText) * 0.7f;
        drawHoverScrollingLabel(context, mouseX, mouseY, fontSmall, setting.getName(),
                x + 2f, y + 7.2f, Math.max(0f, width - valW - 10f), 0.75f,
                Render.reAlpha(labelColor, pAlpha));

        context.getMatrices().push();
        context.getMatrices().translate(x + width - valW - 2, y + 2.5f, 0);
        context.getMatrices().scale(0.7f, 0.7f, 1);
        fontSmall.draw(context, valText, 0, 0, Render.reAlpha(valueColor, pAlpha));
        context.getMatrices().pop();

        float barY = y + 19f;
        float barH = 5f;

        GuiStyle.ghostButton(context.getMatrices(), x, barY, width, barH, 2.5f, hovered || dragging, pAlpha);

        if (visualPercent > 0.01f) {
            Render.roundedRect(context, x, barY, width * visualPercent, barH, 2.5f,
                    Render.reAlpha(ClientColor.getAccentColor(), pAlpha));
        }

        float thumbSize = 8f + (hoverAnim.getSmoothValue() * 1.5f);
        float thumbX = x + (width * visualPercent);
        Render.roundedRect(context, thumbX - (thumbSize / 2f), barY + (barH / 2f) - (thumbSize / 2f),
                thumbSize, thumbSize, thumbSize / 2f,
                Render.reAlpha(ClientColor.getKnobOffColor(), pAlpha));
        Render.roundedRectWithRing(context, thumbX - (thumbSize / 2f), barY + (barH / 2f) - (thumbSize / 2f),
                thumbSize, thumbSize, thumbSize / 2f, 0.6f,
                Render.reAlpha(0x33000000, pAlpha), 0);

        if (dragging) {
            float mousePos = (float) (mouseX - x);
            float newValue = (float) (setting.getMin() + (mousePos / width) * diff);
            newValue = MathHelper.clamp(newValue, (float) setting.getMin(), (float) setting.getMax());

            float step = setting.getStep();
            if (step > 0) {
                newValue = Math.round(newValue / step) * step;
            }
            if (Float.compare(setting.getValue(), newValue) != 0) {
                changedWhileDragging = true;
            }
            setting.setValue(newValue);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (isInside(mouseX, mouseY, x, y + 12, width, 14)) {
            dragging = true;
            return true;
        }
        return false;
    }

    @Override
    public void mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
        if (changedWhileDragging) {
            ConfigManager.requestAutoSave();
            changedWhileDragging = false;
        }
    }

    public boolean isInside(double mx, double my, float x, float y, float w, float h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
}

