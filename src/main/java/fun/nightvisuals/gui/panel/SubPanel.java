package fun.nightvisuals.gui.panel;

import net.minecraft.client.gui.DrawContext;

public interface SubPanel {
    void render(DrawContext context, float x, float y, float width, float height, int mouseX, int mouseY, float alpha);
    boolean mouseClicked(double mx, double my, int button);
    boolean keyPressed(int keyCode, int scanCode, int modifiers);
    boolean charTyped(char chr, int modifiers);
    boolean mouseScrolled(double mx, double my, double amount);
    void resetAnim();

    default boolean keyReleased(int keyCode) { return false; }
}
