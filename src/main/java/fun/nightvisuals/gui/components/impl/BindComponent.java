package fun.nightvisuals.gui.components.impl;

import fun.nightvisuals.config.ConfigManager;
import fun.nightvisuals.gui.components.Component;
import fun.nightvisuals.gui.utils.GuiStyle;
import fun.nightvisuals.gui.utils.GuiTextHelper;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.notifications.NotificationManager;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.input.KeyNameHelper;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import org.lwjgl.glfw.GLFW;

import static fun.nightvisuals.render.font.UIFont.fontSmall;

public class BindComponent extends Component {
    private final Module module;
    private boolean listening;

    public BindComponent(Module module, float width) {
        super(width, 20);
        this.module = module;
    }

    // Рендер
    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta, int alpha, boolean isLight) {
        MatrixStack matrices = context.getMatrices();
        float a = alpha / 255f;
        String key = listening ? "..." : KeyNameHelper.getCompactName(module.getKey());
        float boxW = 20f;
        float boxH = 14f;
        float boxX = x + width - boxW;
        float boxY = y + 3.6f;
        float labelMaxX = module.getKey() != 0 && !listening ? boxX - 20f : boxX;

        drawHoverScrollingLabel(context, mouseX, mouseY, fontSmall, "Клавиша", x + 2f, y + 9.8f,
                Math.max(0f, labelMaxX - x - 8f), 0.7f, Render.reAlpha(GuiStyle.text(), a));

        if (module.getKey() != 0 && !listening) {
            boolean hoveringReset = isInside(mouseX, mouseY, boxX - 20f, y, 16f, height);
            GuiStyle.destructiveButton(matrices, boxX - 18f, y + 3f, 14f, 14f, 5f, hoveringReset, a);
            GuiTextHelper.drawCentered(context, fontSmall, "×", boxX - 11f, y + 9.4f, 0.72f,
                    Render.reAlpha(ClientColor.getKnobColor(), a));
        }

        GuiStyle.ghostButton(matrices, boxX, boxY, boxW, boxH, 6.5f, listening, a);
        float keyScale = GuiTextHelper.fitScale(fontSmall, key, boxW - 5f, 0.58f, 0.38f);
        GuiTextHelper.drawCentered(context, fontSmall, key, boxX + (boxW / 2f), y + 9.8f, keyScale,
                Render.reAlpha(listening ? ClientColor.getKnobColor() : GuiStyle.text(), a));
    }

    // Клик
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        float boxW = 20f;
        float boxX = x + width - boxW;

        if (module.getKey() != 0 && !listening && isInside(mouseX, mouseY, boxX - 20f, y, 16f, height)) {
            module.setKey(0);
            ConfigManager.requestAutoSave();
            NotificationManager.show("Bind", "Клавиша сброшена для " + module.getName(), NotificationManager.Type.BIND);
            return true;
        }

        if (isInside(mouseX, mouseY, boxX, y, boxW, height)) {
            listening = !listening;
            return true;
        }

        if (listening) {
            listening = false;
            return true;
        }
        return false;
    }

    // Клавиша
    @Override
    public boolean onKey(int key, int modifiers) {
        if (!listening) return false;

        if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE) {
            module.setKey(0);
            ConfigManager.requestAutoSave();
            NotificationManager.show("Bind", "Клавиша сброшена для " + module.getName(), NotificationManager.Type.BIND);
        } else if (key != GLFW.GLFW_KEY_UNKNOWN) {
            module.setKey(key);
            ConfigManager.requestAutoSave();
            NotificationManager.show("Bind", "Клавиша " + KeyNameHelper.getDisplayName(key) + " установлена для " + module.getName(), NotificationManager.Type.BIND);
        }
        listening = false;
        return true;
    }

    // Попадание
    public boolean isInside(double mx, double my, float x, float y, float w, float h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
}

