package fun.nightvisuals.gui.components.impl;

import fun.nightvisuals.gui.components.Component;
import fun.nightvisuals.gui.utils.GuiStyle;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.settings.SizeSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;

import static fun.nightvisuals.render.font.UIFont.fontSmall;

public class SizeComponent extends Component {
    private final SizeSetting setting;

    public SizeComponent(SizeSetting setting, float width) {
        super(width, 19f);
        this.setting = setting;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta, int alpha, boolean isLight) {
        MatrixStack matrices = context.getMatrices();
        float a = alpha / 255f;
        int labelColor = GuiStyle.text();
        int valueColor = GuiStyle.textMuted();

        float valueScale = 0.72f;
        String valueText = String.valueOf(setting.getLevel());
        float plusW = fontSmall.getWidth("+") * 0.85f;
        float minusW = fontSmall.getWidth("-") * 0.85f;
        float valueW = fontSmall.getWidth(valueText) * valueScale;

        float plusBoxW = 14f;
        float minusBoxW = 14f;
        float controlY = y + 1.2f;
        float controlH = 14f;
        float textBaseY = y + 3.9f;
        float labelY = y + 8.2f;
        float plusX = x + width - plusBoxW;
        float valueX = plusX - valueW - 6f;
        float minusX = valueX - minusBoxW - 6f;

        drawHoverScrollingLabel(context, mouseX, mouseY, fontSmall, setting.getName(), x + 2f, labelY,
                Math.max(0f, minusX - x - 6f), 0.75f, Render.reAlpha(labelColor, a));

        boolean minusHovered = isInside(mouseX, mouseY, minusX, controlY, minusBoxW, controlH);
        boolean plusHovered = isInside(mouseX, mouseY, plusX, controlY, plusBoxW, controlH);

        GuiStyle.ghostButton(matrices, minusX, controlY, minusBoxW, controlH, 5f, minusHovered, a);
        GuiStyle.ghostButton(matrices, plusX, controlY, plusBoxW, controlH, 5f, plusHovered, a);

        matrices.push();
        matrices.translate(minusX + (minusBoxW / 2f) - (minusW / 2f), textBaseY, 0);
        matrices.scale(0.72f, 0.72f, 1f);
        fontSmall.draw(context, "-", 0, 0, Render.reAlpha(labelColor, a));
        matrices.pop();

        matrices.push();
        matrices.translate(plusX + (plusBoxW / 2f) - (plusW / 2f), textBaseY, 0);
        matrices.scale(0.72f, 0.72f, 1f);
        fontSmall.draw(context, "+", 0, 0, Render.reAlpha(labelColor, a));
        matrices.pop();

        matrices.push();
        matrices.translate(valueX, textBaseY, 0);
        matrices.scale(valueScale, valueScale, 1f);
        fontSmall.draw(context, valueText, 0, 0, Render.reAlpha(valueColor, a));
        matrices.pop();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return false;

        float valueScale = 0.72f;
        String valueText = String.valueOf(setting.getLevel());
        float valueW = fontSmall.getWidth(valueText) * valueScale;
        float plusBoxW = 14f;
        float minusBoxW = 14f;
        float controlY = y + 1.2f;
        float controlH = 14f;
        float plusX = x + width - plusBoxW;
        float valueX = plusX - valueW - 6f;
        float minusX = valueX - minusBoxW - 6f;

        if (isInside(mouseX, mouseY, minusX, controlY, minusBoxW, controlH)) {
            setting.decrement();
            return true;
        }
        if (isInside(mouseX, mouseY, plusX, controlY, plusBoxW, controlH)) {
            setting.increment();
            return true;
        }
        return false;
    }
}

