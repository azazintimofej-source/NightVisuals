package fun.nightvisuals.gui.components.impl;

import fun.nightvisuals.config.ConfigManager;
import fun.nightvisuals.gui.components.Component;
import fun.nightvisuals.gui.utils.GuiStyle;
import fun.nightvisuals.gui.utils.GuiTextHelper;
import fun.nightvisuals.gui.utils.TextInput;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.settings.StringSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;

import static fun.nightvisuals.render.font.UIFont.fontSmall;

public class StringComponent extends Component {
    private final StringSetting setting;
    private final TextInput input;

    public StringComponent(StringSetting setting, float width) {
        super(width, 30);
        this.setting = setting;
        this.input = new TextInput(setting.getName(), TextInput.Filter.ALL);
        this.input.setValue(setting.get());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta, int alpha, boolean isLight) {
        MatrixStack matrices = context.getMatrices();
        float a = alpha / 255f;

        GuiTextHelper.drawLeft(context, fontSmall, setting.getName(),
                x + 2f, y + 7.2f, 0.7f, Render.reAlpha(GuiStyle.text(), a));

        input.render(context, x, y + 14f, width, 14f, a);

        if (!setting.get().equals(input.getValue())) {
            setting.set(input.getValue());
            ConfigManager.requestAutoSave();
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return input.mouseClicked(mouseX, mouseY, x, y + 14f, width, 14f);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        return input.mouseDragged(mouseX, mouseY, button, x, y + 14f, width, 14f);
    }

    @Override
    public boolean onKey(int key, int modifiers) {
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

    public TextInput getInput() { return input; }
}


