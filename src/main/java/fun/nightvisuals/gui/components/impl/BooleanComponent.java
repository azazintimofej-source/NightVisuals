package fun.nightvisuals.gui.components.impl;

import fun.nightvisuals.config.ConfigManager;
import fun.nightvisuals.gui.components.Component;
import fun.nightvisuals.gui.utils.GuiStyle;
import fun.nightvisuals.render.animation.AnimationUtils;
import fun.nightvisuals.gui.utils.GuiTextHelper;
import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.settings.BooleanSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;

import static fun.nightvisuals.render.font.UIFont.fontSmall;

public class BooleanComponent extends Component {
    private final BooleanSetting setting;
    private final AnimationUtils.Spring anim = new AnimationUtils.Spring(120f, 16f);

    public BooleanComponent(BooleanSetting setting, float width) {
        super(width, 20);
        this.setting = setting;
    }

    // Рендер
    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta, int alpha, boolean isLight) {
        MatrixStack matrices = context.getMatrices();
        float a = alpha / 255f;
        boolean hovered = isInside(mouseX, mouseY, x, y, width, height);
        anim.setTarget(setting.get() ? 1.0f : 0.0f);
        anim.update();

        float switchW = 20f;
        float switchH = 11f;
        float switchX = x + width - switchW;
        float switchY = y + ((height - switchH) / 2f) + 0.6f;
        drawHoverScrollingLabel(context, mouseX, mouseY, fontSmall, setting.getName(), x + 2f, y + 9.8f,
                Math.max(0f, switchX - x - 8f), 0.7f, Render.reAlpha(GuiStyle.text(), a));

        GuiStyle.ghostButton(matrices, switchX, switchY, switchW, switchH, switchH / 2f, hovered, a);
        if (!setting.get()) {
            Render.roundedRect(matrices, switchX, switchY, switchW, switchH, switchH / 2f,
                    Render.reAlpha(ClientColor.getTrackOffColor(), a * 0.95f));
            Render.roundedRect(matrices, switchX - 0.35f, switchY - 0.35f, switchW + 0.7f, switchH + 0.7f, switchH / 2f + 0.35f,
                    Render.reAlpha(ClientColor.getBorderColor(), a * 0.42f));
        }
        float progress = anim.getSmoothValue();
        if (progress > 0.01f) {
            int accentFill = Render.reAlpha(ClientColor.getAccentColor(), a * progress);
            Render.roundedRect(matrices, switchX, switchY, switchW, switchH, switchH / 2f, accentFill);
            Render.roundedRect(matrices, switchX - 0.35f, switchY - 0.35f, switchW + 0.7f, switchH + 0.7f, switchH / 2f + 0.35f,
                    Render.reAlpha(ClientColor.getAccentColor(), a * progress * 0.42f));
        }

        float dot = 8f;
        float dotX = switchX + 1.5f + progress * (switchW - dot - 3f);
        int knobColor = setting.get() ? ClientColor.getKnobColor() : ClientColor.getKnobOffColor();
        Render.roundedRect(matrices, dotX, switchY + 1.5f, dot, dot, dot / 2f, Render.reAlpha(knobColor, a));
    }

    // Клик
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (isInside(mouseX, mouseY, x, y, width, height)) {
            setting.set(!setting.get());
            ConfigManager.requestAutoSave();
            return true;
        }
        return false;
    }
}

