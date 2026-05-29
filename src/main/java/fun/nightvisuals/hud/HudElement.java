package fun.nightvisuals.hud;

import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.IdentityHashMap;
import java.util.Map;

public interface HudElement {
    Map<HudElement, float[]> DRAG_STATE = new IdentityHashMap<>();
    Map<HudElement, HudHoverState> HOVER_STATES = new IdentityHashMap<>();

    void render(DrawContext context);
    int getX();
    int getY();
    int getWidth();
    int getHeight();
    void setX(int x);
    void setY(int y);
    String getName();

    default boolean isDraggable() { return true; }

    default boolean isHovered(double mouseX, double mouseY) {
        return mouseX >= getX() && mouseX <= getX() + getWidth()
                && mouseY >= getY() && mouseY <= getY() + getHeight();
    }

    default Module getSettingsModule() {
        String hudKey = normalizeName(getName());
        for (Module module : ModuleManager.modules) {
            if (module.getCategory() != Module.Category.HUD) continue;
            if (normalizeName(module.getName()).equals(hudKey)) return module;
        }
        return null;
    }

    private static String normalizeName(String name) {
        return name == null ? "" : name.replaceAll("[^A-Za-z0-9]", "").toLowerCase();
    }

    default HudHoverState getHoverState() {
        return HOVER_STATES.computeIfAbsent(this, k -> new HudHoverState());
    }

    default boolean updateHover() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.getWindow() == null) return false;
        double mouseX = mc.mouse.getX() * mc.getWindow().getScaledWidth() / mc.getWindow().getWidth();
        double mouseY = mc.mouse.getY() * mc.getWindow().getScaledHeight() / mc.getWindow().getHeight();
        return getHoverState().update(this, mouseX, mouseY);
    }

    default float getHoverProgress() {
        return getHoverState().getProgress();
    }

    default float getHoverScale(float maxBoost) {
        return getHoverState().getScale(maxBoost);
    }

    default float getHoverLift(float maxLift) {
        return getHoverState().getLiftOffset(maxLift);
    }

    default float getHoverHighlightAlpha(float maxAlpha) {
        return getHoverState().getHighlightAlpha(maxAlpha);
    }

    default void clampToScreen(int margin) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) return;
        int screenW = client.getWindow().getScaledWidth();
        int screenH = client.getWindow().getScaledHeight();
        int maxX = Math.max(margin, screenW - getWidth() - margin);
        int maxY = Math.max(margin, screenH - getHeight() - margin);
        setX(MathHelper.clamp(getX(), margin, maxX));
        setY(MathHelper.clamp(getY(), margin, maxY));
    }

    default void constrainToScreen(MinecraftClient client, int margin) {
        int screenW = client.getWindow().getScaledWidth();
        int screenH = client.getWindow().getScaledHeight();
        setX(Math.max(margin, Math.min(getX(), screenW - getWidth() - margin)));
        setY(Math.max(margin, Math.min(getY(), screenH - getHeight() - margin)));
    }

    default void updateDragging(int mouseX, int mouseY) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.getWindow() == null) return;
        if (!(client.currentScreen instanceof ChatScreen)) return;

        float[] state = DRAG_STATE.computeIfAbsent(this, k -> new float[3]);
        boolean dragging = state[0] > 0.5f;

        boolean mouseDown = GLFW.glfwGetMouseButton(client.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean shiftDown = GLFW.glfwGetKey(client.getWindow().getHandle(), GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(client.getWindow().getHandle(), GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;

        if (mouseDown) {
            if (!dragging && isHovered(mouseX, mouseY)) {
                if (HudDragManager.tryCapture(this)) {
                    state[0] = 1f;
                    state[1] = mouseX - getX();
                    state[2] = mouseY - getY();
                }
            }
        } else {
            if (dragging) {
                HudDragManager.release(this);
                constrainToScreen(client, 6);
                HudLayoutManager.syncDraggedPosition(this);
            }
            state[0] = 0f;
        }

        if (state[0] > 0.5f) {
            int rawX = mouseX - (int) state[1];
            int rawY = mouseY - (int) state[2];

            if (shiftDown) {
                int grid = 8;
                rawX = Math.round((float) rawX / grid) * grid;
                rawY = Math.round((float) rawY / grid) * grid;
            }

            setX(rawX);
            setY(rawY);
        }
    }
}