package fun.nightvisuals.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.client.util.CursorManager;
import fun.nightvisuals.gui.components.SettingsPanel;
import fun.nightvisuals.hud.HudElement;
import fun.nightvisuals.module.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;

public final class HudSettingsOverlay {

    private static final SettingsPanel PANEL = new SettingsPanel();

    private static HudElement activeElement;
    private static Module activeModule;

    private static boolean draggingElement = false;

    private static boolean closeButtonHovered = false;

    private static double dragOffsetX = 0.0;
    private static double dragOffsetY = 0.0;

    private HudSettingsOverlay() {
    }

    public static boolean isCloseButtonHovered() {
        return closeButtonHovered;
    }

    public static void updateCloseHovered(boolean hovered) {
        closeButtonHovered = hovered;
    }

    public static boolean open(HudElement element, Module module, double clickX, double clickY) {
        if (element == null || module == null) {
            return false;
        }

        MinecraftClient client = MinecraftClient.getInstance();

        if (client == null) {
            return false;
        }

        activeElement = element;
        activeModule = module;

        draggingElement = false;

        PANEL.openFloating(
                module,
                element.getX(),
                element.getY(),
                element.getWidth(),
                element.getHeight(),
                (int) clickX,
                (int) clickY,
                client.getWindow().getScaledHeight()
        );

        return true;
    }

    public static void render(DrawContext context, int mouseX, int mouseY, float delta) {
        if (!PANEL.isVisible()) {
            updateCloseHovered(false);
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        MinecraftClient mc = MinecraftClient.getInstance();
        mouseX = (int)(mc.mouse.getX() * mc.getWindow().getScaledWidth() / (double)mc.getWindow().getWidth());
        mouseY = (int)(mc.mouse.getY() * mc.getWindow().getScaledHeight() / (double)mc.getWindow().getHeight());

        if (draggingElement && activeElement != null && activeElement.isDraggable()) {
            activeElement.setX((int) (mouseX - dragOffsetX));
            activeElement.setY((int) (mouseY - dragOffsetY));
        }

        if (client != null && PANEL.isVisible() && activeElement != null && activeModule != null) {
            int anchorCenterX = activeElement.getX() + (activeElement.getWidth() / 2);
            int anchorCenterY = activeElement.getY() + (activeElement.getHeight() / 2);

            PANEL.refreshFloatingAnchor(
                    activeElement.getX(),
                    activeElement.getY(),
                    activeElement.getWidth(),
                    activeElement.getHeight(),
                    anchorCenterX,
                    anchorCenterY,
                    client.getWindow().getScaledHeight()
            );
        }

        MatrixStack matrices = context.getMatrices();
        matrices.push();
        matrices.translate(0.0F, 0.0F, 1000.0F);
        RenderSystem.disableDepthTest();
        PANEL.render(context, mouseX, mouseY, delta);
        context.draw();
        RenderSystem.enableDepthTest();
        matrices.pop();
    }

    public static boolean mouseClicked(double mouseX, double mouseY, int button) {

        if (!PANEL.isVisible()) {
            return false;
        }

        if (PANEL.isMouseOver(mouseX, mouseY)) {
            return PANEL.mouseClicked(mouseX, mouseY, button);
        }

        if (button == 0 && activeElement != null && activeElement.isDraggable() && isOverElement(mouseX, mouseY)) {

            draggingElement = true;

            dragOffsetX = mouseX - activeElement.getX();
            dragOffsetY = mouseY - activeElement.getY();

            return true;
        }

        if (button == 0 || button == 1 || button == 2) {
            close();
            return true;
        }

        return false;
    }

    public static boolean mouseReleased(double mouseX, double mouseY, int button) {

        if (!PANEL.isVisible()) {
            return false;
        }

        if (button == 0 && draggingElement) {
            draggingElement = false;
            return true;
        }

        PANEL.mouseReleased(mouseX, mouseY, button);

        return true;
    }

    public static boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {

        if (draggingElement && activeElement != null && activeElement.isDraggable()) {

            activeElement.setX((int) (mouseX - dragOffsetX));
            activeElement.setY((int) (mouseY - dragOffsetY));

            return true;
        }

        return PANEL.isVisible() && PANEL.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    public static boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        return PANEL.isVisible() && PANEL.onMouseScroll(mouseX, mouseY, amount);
    }

    public static boolean keyPressed(int keyCode, int modifiers) {

        if (!PANEL.isVisible()) {
            return false;
        }

        PANEL.onKey(keyCode, modifiers);

        if (keyCode == 256) {
            close();
        }

        return true;
    }

    public static boolean keyReleased(int keyCode) {

        if (!PANEL.isVisible()) {
            return false;
        }

        PANEL.onKeyReleased(keyCode);

        return true;
    }

    public static boolean charTyped(char chr) {

        if (!PANEL.isVisible()) {
            return false;
        }

        PANEL.onChar(chr);

        return true;
    }

    public static boolean isVisible() {
        return PANEL.isVisible();
    }

    public static boolean isMouseOver(double mouseX, double mouseY) {
        return PANEL.isVisible() && (PANEL.isMouseOver(mouseX, mouseY) || isOverElement(mouseX, mouseY));
    }

    public static void close() {
        PANEL.close();

        activeElement = null;
        activeModule = null;

        draggingElement = false;
        updateCloseHovered(false);
        CursorManager.reset();
    }

    private static boolean isOverElement(double mouseX, double mouseY) {

        if (activeElement == null) {
            return false;
        }

        return mouseX >= activeElement.getX()
                && mouseX <= activeElement.getX() + activeElement.getWidth()
                && mouseY >= activeElement.getY()
                && mouseY <= activeElement.getY() + activeElement.getHeight();
    }
}