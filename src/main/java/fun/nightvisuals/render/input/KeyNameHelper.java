package fun.nightvisuals.render.input;

import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class KeyNameHelper {
    private KeyNameHelper() {}

    public static String getDisplayName(int key) {
        if (key <= 0 || key == GLFW.GLFW_KEY_UNKNOWN) return "None";

        switch (key) {
            case GLFW.GLFW_KEY_LEFT_SHIFT: return "LShift";
            case GLFW.GLFW_KEY_RIGHT_SHIFT: return "RShift";
            case GLFW.GLFW_KEY_LEFT_CONTROL: return "LCtrl";
            case GLFW.GLFW_KEY_RIGHT_CONTROL: return "RCtrl";
            case GLFW.GLFW_KEY_CAPS_LOCK: return "Caps";
            case GLFW.GLFW_KEY_SPACE: return "Space";
            case GLFW.GLFW_KEY_TAB: return "Tab";
            case GLFW.GLFW_KEY_LEFT_ALT: return "LAlt";
            case GLFW.GLFW_KEY_RIGHT_ALT: return "RAlt";
            case GLFW.GLFW_KEY_ENTER: return "Enter";
            case GLFW.GLFW_KEY_BACKSPACE: return "Backspace";
            case GLFW.GLFW_KEY_ESCAPE: return "Esc";
            case GLFW.GLFW_KEY_DELETE: return "Delete";
        }

        String translation = getKeyboardTranslation(key);
        if (translation != null) {
            return translation.length() == 1 ? translation.toUpperCase()
                    : translation.substring(0, 1).toUpperCase() + translation.substring(1);
        }

        String glfwName = GLFW.glfwGetKeyName(key, 0);
        if (glfwName == null) return "K" + key;
        return glfwName.length() == 1 ? glfwName.toUpperCase()
                : glfwName.substring(0, 1).toUpperCase() + glfwName.substring(1);
    }

    public static String getUpperName(int key) {
        if (key <= 0 || key == GLFW.GLFW_KEY_UNKNOWN) return "NONE";

        switch (key) {
            case GLFW.GLFW_KEY_LEFT_SHIFT: return "LSFT";
            case GLFW.GLFW_KEY_RIGHT_SHIFT: return "RSFT";
            case GLFW.GLFW_KEY_LEFT_CONTROL: return "LCTRL";
            case GLFW.GLFW_KEY_RIGHT_CONTROL: return "RCTRL";
            case GLFW.GLFW_KEY_CAPS_LOCK: return "CAPS";
            case GLFW.GLFW_KEY_SPACE: return "SPACE";
            case GLFW.GLFW_KEY_TAB: return "TAB";
            case GLFW.GLFW_KEY_LEFT_ALT: return "LALT";
            case GLFW.GLFW_KEY_RIGHT_ALT: return "RALT";
            case GLFW.GLFW_KEY_ENTER: return "ENTER";
            case GLFW.GLFW_KEY_BACKSPACE: return "BSPC";
            case GLFW.GLFW_KEY_ESCAPE: return "ESC";
            case GLFW.GLFW_KEY_DELETE: return "DEL";
        }

        String translation = getKeyboardTranslation(key);
        if (translation != null) return translation.toUpperCase();

        String glfwName = GLFW.glfwGetKeyName(key, 0);
        return (glfwName == null ? "K" + key : glfwName).toUpperCase();
    }

    public static String getCompactName(int key) {
        if (key <= 0 || key == GLFW.GLFW_KEY_UNKNOWN) return "-";

        switch (key) {
            case GLFW.GLFW_KEY_LEFT_SHIFT: return "LS";
            case GLFW.GLFW_KEY_RIGHT_SHIFT: return "RS";
            case GLFW.GLFW_KEY_LEFT_CONTROL: return "LC";
            case GLFW.GLFW_KEY_RIGHT_CONTROL: return "RC";
            case GLFW.GLFW_KEY_LEFT_ALT: return "LA";
            case GLFW.GLFW_KEY_RIGHT_ALT: return "RA";
            case GLFW.GLFW_KEY_SPACE: return "SP";
            case GLFW.GLFW_KEY_TAB: return "TB";
            case GLFW.GLFW_KEY_CAPS_LOCK: return "CP";
            case GLFW.GLFW_KEY_ENTER: return "EN";
            case GLFW.GLFW_KEY_BACKSPACE: return "BS";
            case GLFW.GLFW_KEY_DELETE: return "DL";
            case GLFW.GLFW_KEY_ESCAPE: return "EC";
            default:
                String display = getDisplayName(key);
                if (display.isEmpty()) return "?";
                if (display.length() <= 2) return display.toUpperCase();
                return display.substring(0, 2).toUpperCase();
        }
    }

    private static String getKeyboardTranslation(int key) {
        try {
            String name = InputUtil.fromKeyCode(key, 0).getTranslationKey();
            if (name != null && name.startsWith("key.keyboard.")) {
                return name.replace("key.keyboard.", "");
            }
        } catch (Exception ignored) {
        }
        return null;
    }
}
