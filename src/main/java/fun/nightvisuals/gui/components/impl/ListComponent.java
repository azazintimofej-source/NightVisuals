package fun.nightvisuals.gui.components.impl;

import fun.nightvisuals.config.ConfigManager;
import fun.nightvisuals.gui.components.Component;
import fun.nightvisuals.gui.utils.GuiStyle;
import fun.nightvisuals.gui.utils.GuiTextHelper;
import fun.nightvisuals.gui.utils.TextInput;
import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.settings.ListSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import org.lwjgl.glfw.GLFW;

import java.util.List;

import static fun.nightvisuals.render.font.UIFont.fontSmall;

public class ListComponent extends Component {
    private final ListSetting setting;
    private final TextInput input;

    private static final float ROW_H = 16f;
    private static final float INPUT_H = 14f;
    private static final float PADDING = 4f;

    private float addHover;
    private float addPress;
    private boolean addWasPressed;

    private boolean cursorHandActive;

    public ListComponent(ListSetting setting, float width) {
        super(width, 30);
        this.setting = setting;
        this.input = new TextInput("", TextInput.Filter.ALL);
    }

    private float calcHeight() {
        List<String> list = setting.get();
        return PADDING + INPUT_H + PADDING + (list.size() * ROW_H) + PADDING;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta, int alpha, boolean isLight) {
        height = calcHeight();
        MatrixStack matrices = context.getMatrices();

        float a = alpha / 255f;
        int textColor = Render.reAlpha(GuiStyle.text(), a);
        int mutedColor = Render.reAlpha(GuiStyle.textMuted(), a);

        GuiTextHelper.drawLeft(context, fontSmall, setting.getName(),
                x + 2f, y + 2f, 0.7f, textColor);

        input.render(context, x, y + PADDING + 6f, width - 24f, INPUT_H, a);

        float btnX = x + width - 20f;
        float btnY = y + PADDING + 6f;

        boolean hovered =
                mouseX >= btnX && mouseX <= btnX + 18f &&
                        mouseY >= btnY && mouseY <= btnY + INPUT_H;

        if (hovered && !cursorHandActive) {
            GLFW.glfwSetCursor(GLFW.glfwGetCurrentContext(),
                    GLFW.glfwCreateStandardCursor(GLFW.GLFW_HAND_CURSOR));
            cursorHandActive = true;
        }

        if (!hovered && cursorHandActive) {
            GLFW.glfwSetCursor(GLFW.glfwGetCurrentContext(),
                    GLFW.glfwCreateStandardCursor(GLFW.GLFW_ARROW_CURSOR));
            cursorHandActive = false;
        }

        if (hovered) {
            addHover += (1.0f - addHover) * (0.35f * delta);
        } else {
            addHover += (0.0f - addHover) * (0.35f * delta);
        }

        boolean pressed =
                hovered &&
                        GLFW.glfwGetMouseButton(GLFW.glfwGetCurrentContext(),
                                GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;

        if (pressed && !addWasPressed) {
            addPress = 1.0f;
        }

        addWasPressed = pressed;

        addPress += (0.0f - addPress) * (0.22f * delta);

        float scale = 1.0f + addHover * 0.08f - addPress * 0.06f;

        matrices.push();
        matrices.translate(btnX + 9f, btnY + 7f, 0);
        matrices.scale(scale, scale, 1.0f);
        matrices.translate(-(btnX + 9f), -(btnY + 7f), 0);

        Render.roundedRect(matrices, btnX, btnY, 18f, INPUT_H,
                4f, Render.reAlpha(GuiStyle.accent(), a));

        GuiTextHelper.drawCentered(context, fontSmall, "+",
                btnX + 9f, btnY + 5f, 0.8f, Render.reAlpha(ClientColor.getTextColor(), a));

        matrices.pop();

        List<String> list = setting.get();
        float itemY = y + PADDING + 6f + INPUT_H + PADDING;

        for (String word : list) {
            Render.roundedRect(matrices, x + 2f, itemY, width - 4f, ROW_H - 2f,
                    4f, Render.reAlpha(GuiStyle.card(), a));

            GuiTextHelper.drawLeft(context, fontSmall, word,
                    x + 6f, itemY + 5f, 0.7f, textColor);

            float crossW = fontSmall.getWidth("×") * 0.8f;
            float crossX = x + width - 6f - crossW;

            boolean hoveredCross =
                    mouseX >= crossX &&
                            mouseX <= crossX + crossW &&
                            mouseY >= itemY + 2f &&
                            mouseY <= itemY + ROW_H - 2f;

            int crossColor = hoveredCross
                    ? Render.reAlpha(ClientColor.getErrorColor(), a)
                    : mutedColor;

            GuiTextHelper.drawLeft(context, fontSmall, "×",
                    crossX, itemY + 5f, 0.8f, crossColor);

            itemY += ROW_H;
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        float btnX = x + width - 20f;
        float btnY = y + PADDING + 6f;

        if (mouseX >= btnX && mouseX <= btnX + 18f &&
                mouseY >= btnY && mouseY <= btnY + INPUT_H) {

            String val = input.getValue();
            if (!val.isBlank()) {
                setting.add(val);
                ConfigManager.requestAutoSave();
                input.setValue("");
            }
            return true;
        }

        List<String> list = setting.get();
        float itemY = y + PADDING + 6f + INPUT_H + PADDING;

        for (String word : list) {
            float crossX = x + width - 16f;

            if (mouseX >= crossX && mouseX <= crossX + 12f &&
                    mouseY >= itemY && mouseY <= itemY + ROW_H - 2f) {

                setting.remove(word);
                ConfigManager.requestAutoSave();
                return true;
            }

            itemY += ROW_H;
        }

        return input.mouseClicked(mouseX, mouseY, x,
                y + PADDING + 6f, width - 24f, INPUT_H);
    }

    @Override
    public boolean onKey(int key, int modifiers) {
        if (key == 257) {
            String val = input.getValue();
            if (!val.isBlank()) {
                setting.add(val);
                ConfigManager.requestAutoSave();
                input.setValue("");
            }
            return true;
        }
        return input.keyPressed(key, modifiers);
    }

    @Override
    public boolean onKeyReleased(int key) {
        return input.keyReleased(key);
    }

    @Override
    public boolean onChar(char c) {
        return c != 8 && input.charTyped(c);
    }

    @Override
    public void mouseReleased(double mouseX, double mouseY, int button) {
        input.mouseReleased(button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        return input.mouseDragged(mouseX, mouseY, button,
                x, y + PADDING + 6f, width - 24f, INPUT_H);
    }
}