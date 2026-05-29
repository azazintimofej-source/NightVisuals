package fun.nightvisuals.client.util;

import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

public final class CursorManager {

    private static long arrowCursor;
    private static long handCursor;

    private static boolean initialized;
    private static boolean hovered;

    private static boolean frameHover = false;

    private CursorManager() {
    }

    public static void requestHover(boolean state) {
        if (state) frameHover = true;
    }

    public static void flushFrame() {
        setHover(frameHover);
        frameHover = false;
    }

    public static void init() {
        if (initialized) {
            return;
        }

        arrowCursor = GLFW.glfwCreateStandardCursor(GLFW.GLFW_ARROW_CURSOR);
        handCursor = GLFW.glfwCreateStandardCursor(GLFW.GLFW_HAND_CURSOR);

        initialized = true;
    }

    public static void setHover(boolean state) {
        if (!initialized || hovered == state) return;
        hovered = state;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) return;
        GLFW.glfwSetCursor(
                client.getWindow().getHandle(),
                state ? handCursor : arrowCursor
        );
    }

    public static void reset() {
        setHover(false);
    }

    public static void destroy() {
        if (!initialized) {
            return;
        }

        GLFW.glfwDestroyCursor(arrowCursor);
        GLFW.glfwDestroyCursor(handCursor);

        initialized = false;
    }

    public static void forceHand() {
        if (!initialized) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) return;
        GLFW.glfwSetCursor(client.getWindow().getHandle(), handCursor);
        hovered = true;
        frameHover = true;
    }
}