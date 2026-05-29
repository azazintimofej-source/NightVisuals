package fun.nightvisuals.gui.components.impl;

import fun.nightvisuals.config.ConfigManager;
import fun.nightvisuals.gui.components.Component;
import fun.nightvisuals.gui.utils.GuiStyle;
import fun.nightvisuals.gui.utils.GuiTextHelper;
import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.input.KeyNameHelper;
import fun.nightvisuals.settings.KeybindSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import org.lwjgl.glfw.GLFW;

import static fun.nightvisuals.render.font.UIFont.fontSmall;

public class KeybindComponent extends Component {
    private final KeybindSetting setting;
    private boolean listening = false;

    public KeybindComponent(KeybindSetting setting, float width) {
        super(width, 20);
        this.setting = setting;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta, int alpha, boolean isLight) {
        MatrixStack matrices = context.getMatrices();
        float a = alpha / 255f;
        String key = listening ? "..." : KeyNameHelper.getCompactName(setting.getKey());
        float boxW = 20f;
        float boxH = 14f;
        float boxX = x + width - boxW;
        float boxY = y + 3.6f;
        float labelMaxX = setting.getKey() != -1 && !listening ? boxX - 20f : boxX;

        if (setting.getKey() != -1 && !listening) {
            boolean hoveringReset = mouseX >= boxX - 20 && mouseX <= boxX - 4 && mouseY >= y && mouseY <= y + height;
            GuiStyle.destructiveButton(matrices, boxX - 18f, y + 3f, 14f, 14f, 5f, hoveringReset, a);
            GuiTextHelper.drawCentered(context, fontSmall, "×", boxX - 11f, y + 9.4f, 0.72f,
                    Render.reAlpha(ClientColor.getKnobColor(), a));
        }

        drawHoverScrollingLabel(context, mouseX, mouseY, fontSmall, setting.getName(), x + 2f, y + 9.8f,
                Math.max(0f, labelMaxX - x - 8f), 0.7f, Render.reAlpha(GuiStyle.text(), a));

        GuiStyle.ghostButton(matrices, boxX, boxY, boxW, boxH, 6.5f, listening, a);
        float keyScale = GuiTextHelper.fitScale(fontSmall, key, boxW - 5f, 0.58f, 0.38f);
        GuiTextHelper.drawCentered(context, fontSmall, key, boxX + (boxW / 2f), y + 9.8f, keyScale,
                Render.reAlpha(listening ? ClientColor.getKnobColor() : GuiStyle.text(), a));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        float bw = 20f;
        float bx = x + width - bw;

        if (setting.getKey() != -1 && !listening) {
            if (mouseX >= bx - 20 && mouseX <= bx - 4 && mouseY >= y && mouseY <= y + height) {
                setting.setKey(-1);
                ConfigManager.requestAutoSave();
                return true;
            }
        }

        if (isInside(mouseX, mouseY, bx, y, bw, height)) {
            listening = !listening;
            return true;
        }

        if (listening) listening = false;
        return false;
    }

    @Override
    public boolean onKey(int key, int modifiers) {
        if (listening) {
            if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE) {
                setting.setKey(-1);
            } else if (key != GLFW.GLFW_KEY_UNKNOWN) {
                setting.setKey(key);
            }
            ConfigManager.requestAutoSave();
            listening = false;
            return true;
        }
        return false;
    }

    public boolean isInside(double mx, double my, float x, float y, float w, float h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override public void mouseReleased(double mouseX, double mouseY, int button) {}
}

