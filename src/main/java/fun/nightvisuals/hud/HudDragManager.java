package fun.nightvisuals.hud;

public class HudDragManager {
    private static HudElement draggingElement = null;

    public static boolean tryCapture(HudElement element) {
        if (draggingElement == null) {
            draggingElement = element;
            return true;
        }
        return draggingElement == element;
    }

    public static void release(HudElement element) {
        if (draggingElement == element) draggingElement = null;
    }
}