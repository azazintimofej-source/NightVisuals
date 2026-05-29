package fun.nightvisuals.gui.components.impl;

import fun.nightvisuals.config.ConfigManager;
import fun.nightvisuals.gui.components.Component;
import fun.nightvisuals.gui.utils.ColorPickerDrawer;
import fun.nightvisuals.gui.utils.GuiStyle;
import fun.nightvisuals.gui.utils.GuiTextHelper;
import fun.nightvisuals.gui.utils.TextInput;
import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.settings.ColorSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import org.lwjgl.glfw.GLFW;

import java.awt.Color;

import static fun.nightvisuals.render.font.UIFont.fontSmall;

public class ColorComponent extends Component {
    private final ColorSetting setting;
    private final TextInput input = new TextInput("#RRGGBB", TextInput.Filter.HEX_COLOR);
    private boolean opened = false;
    private boolean draggingPicker = false;
    private boolean draggingHue = false;
    private boolean changedWhileDragging = false;

    public ColorComponent(ColorSetting setting, float width) {
        super(width, 20);
        this.setting = setting;
        this.input.setValue(formatColor(setting.getColor()));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta, int alpha, boolean isLight) {
        MatrixStack matrices = context.getMatrices();
        float a = alpha / 255f;
        float swatchW = 20f;
        float swatchH = 14f;
        float swatchX = x + width - swatchW;
        float swatchY = y + 3.6f;
        drawHoverScrollingLabel(context, mouseX, mouseY, fontSmall, setting.getName(), x + 2f, y + 9.8f,
                Math.max(0f, swatchX - x - 8f), 0.7f, Render.reAlpha(GuiStyle.text(), a));

        GuiStyle.ghostButton(matrices, swatchX, swatchY, swatchW, swatchH, 5f, opened, a);
        Render.roundedRect(matrices, swatchX + 2f, swatchY + 2f, swatchW - 4f, swatchH - 4f, 3.4f,
                Render.reAlpha(ClientColor.getBorderColor(), a * 0.9f));
        Render.roundedRect(matrices, swatchX + 3f, swatchY + 3f, swatchW - 6f, swatchH - 6f, 3f,
                Render.reAlpha(setting.getColor(), a));

        if (opened) {
            float pY = y + 24f;
            this.height = 132;

            GuiStyle.floatingPanel(matrices, x, pY, width, 106, 8f, a);

            ColorPickerDrawer.drawHueSlider(matrices, x + 5, pY + 6, width - 10, 8, setting.getColor());
            ColorPickerDrawer.drawPicker(matrices, x + 5, pY + 20, width - 10, 48, setting.getColor());
            if (!input.isFocused()) {
                input.setValue(formatColor(setting.getColor()));
            }
            drawHexInput(context, pY, a);

            if (draggingPicker || draggingHue) updateColor(mouseX, mouseY, pY);
        } else {
            this.height = 20;
        }
    }

    private void updateColor(double mouseX, double mouseY, float pY) {
        float[] hsb = Color.RGBtoHSB((setting.getColor() >> 16) & 0xFF, (setting.getColor() >> 8) & 0xFF, setting.getColor() & 0xFF, null);
        if (draggingPicker) {
            float s = Math.max(0, Math.min(1, (float) ((mouseX - (x + 5f)) / (width - 10f))));
            float b = Math.max(0, Math.min(1, 1.0f - (float) ((mouseY - (pY + 20f)) / 48f)));
            changedWhileDragging = true;
            setting.setColor(Color.HSBtoRGB(hsb[0], s, b) | 0xFF000000);
        }
        if (draggingHue) {
            float hue = Math.max(0, Math.min(1, (float) ((mouseX - (x + 5f)) / (width - 10f))));
            changedWhileDragging = true;
            setting.setColor(Color.HSBtoRGB(hue, hsb[1], hsb[2]) | 0xFF000000);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (isInside(mouseX, mouseY, x + width - 28, y, 28, 20)) {
            opened = !opened;
            if (!opened) {
                applyTypedColor(true);
            }
            return true;
        }
        if (opened) {
            float pY = y + 24f;
            float inputX = x + 5f;
            float inputY = pY + 86f;
            float inputW = width - 10f;
            float inputH = 16f;
            boolean hadInputFocus = input.isFocused();
            if (input.mouseClicked(mouseX, mouseY, inputX, inputY, inputW, inputH)) {
                return true;
            }
            if (hadInputFocus) {
                applyTypedColor(true);
            }
            if (isInside(mouseX, mouseY, x + 5f, pY + 20f, width - 10f, 48f)) { draggingPicker = true; return true; }
            if (isInside(mouseX, mouseY, x + 5f, pY + 6f, width - 10f, 8f)) { draggingHue = true; return true; }
        }
        return false;
    }

    @Override
    public void mouseReleased(double mouseX, double mouseY, int button) {
        draggingPicker = draggingHue = false;
        if (changedWhileDragging) {
            ConfigManager.requestAutoSave();
            changedWhileDragging = false;
        }
        input.mouseReleased(button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (!opened) return false;
        float pY = y + 24f;
        if (draggingPicker || draggingHue) {
            updateColor(mouseX, mouseY, pY);
            return true;
        }
        return input.mouseDragged(mouseX, mouseY, button, x + 5f, pY + 86f, width - 10f, 16f);
    }

    @Override
    public boolean onKey(int key, int modifiers) {
        if (!opened || !input.isFocused()) return false;

        if (key == GLFW.GLFW_KEY_ENTER) {
            applyTypedColor(true);
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            input.setValue(formatColor(setting.getColor()));
            input.setFocused(false);
            return true;
        }
        if (input.keyPressed(key, modifiers)) {
            return true;
        }

        Character hexChar = mapKeyToHexChar(key);
        if (hexChar != null) {
            return input.charTyped(hexChar);
        }
        return false;
    }

    @Override
    public boolean onKeyReleased(int key) {
        return opened && input.isFocused() && input.keyReleased(key);
    }

    @Override
    public boolean onChar(char c) {
        return false;
    }

    private void drawHexInput(DrawContext context, float pY, float alpha) {
        MatrixStack matrices = context.getMatrices();
        float inputX = x + 5f;
        float inputY = pY + 86f;
        float inputW = width - 10f;

        GuiTextHelper.drawLeft(context, fontSmall, "HEX", inputX, pY + 81f, 0.58f, Render.reAlpha(GuiStyle.textMuted(), alpha));
        input.render(context, inputX, inputY, inputW, 16f, alpha);
    }

    private void applyTypedColor(boolean loseFocus) {
        Integer parsed = parseColor(input.getValue());
        if (parsed != null) {
            boolean changed = setting.getColor() != parsed;
            setting.setColor(parsed);
            input.setValue(formatColor(parsed));
            if (changed) {
                ConfigManager.requestAutoSave();
            }
        } else {
            input.setValue(formatColor(setting.getColor()));
        }
        if (loseFocus) input.setFocused(false);
    }

    private Integer parseColor(String text) {
        if (text == null) return null;
        String normalized = text.trim().replace("#", "");
        if (normalized.length() != 6 && normalized.length() != 8) return null;
        if (!normalized.matches("[0-9a-fA-F]+")) return null;
        try {
            long value = Long.parseLong(normalized, 16);
            if (normalized.length() == 6) {
                return (int) (0xFF000000L | value);
            }
            return (int) value;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private String formatColor(int color) {
        return String.format("#%08X", color);
    }

    private Character mapKeyToHexChar(int key) {
        if (key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9) {
            return (char) ('0' + (key - GLFW.GLFW_KEY_0));
        }
        if (key >= GLFW.GLFW_KEY_KP_0 && key <= GLFW.GLFW_KEY_KP_9) {
            return (char) ('0' + (key - GLFW.GLFW_KEY_KP_0));
        }
        if (key >= GLFW.GLFW_KEY_A && key <= GLFW.GLFW_KEY_F) {
            return (char) ('A' + (key - GLFW.GLFW_KEY_A));
        }
        return null;
    }
}

