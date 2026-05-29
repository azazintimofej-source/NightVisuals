package fun.nightvisuals.gui.utils;

import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.color.ColorUtils;
import fun.nightvisuals.render.core.RenderContext;
import fun.nightvisuals.render.effects.GlowRenderer;
import fun.nightvisuals.render.shader.ShaderRenderer;
import fun.nightvisuals.module.render.ClientColor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import org.lwjgl.glfw.GLFW;

import static fun.nightvisuals.render.font.UIFont.fontSmall;

public class TextInput {

    private String value = "";
    private boolean focused = false;
    private int caret = 0;
    private int selectionStart = 0;
    private int selectionEnd = 0;
    private boolean draggingSelection = false;
    private int dragAnchor = 0;
    private long lastClickTime = 0L;
    private String undoValue = "";

    private boolean backspaceHeld = false;
    private boolean backspaceCtrl = false;
    private long backspaceHeldSince = 0;
    private long lastBackspaceRepeat = 0;
    private int backspaceRepeatCount = 0;

    private static final long BACKSPACE_INITIAL_DELAY = 350;
    private static final long DOUBLE_CLICK_DELAY = 250;

    public enum Filter { ALL, ASCII_ONLY, HEX_COLOR }
    private final Filter filter;
    private final String placeholder;

    public TextInput(String placeholder, Filter filter) {
        this.placeholder = placeholder;
        this.filter = filter;
    }

    public String getValue() { return value; }
    public void setValue(String value) {
        this.value = sanitizeValue(value);
        caret = this.value.length();
        clearSelection();
        draggingSelection = false;
    }
    public void clear() {
        value = "";
        caret = 0;
        clearSelection();
        draggingSelection = false;
    }
    public boolean isFocused() { return focused; }
    public void setFocused(boolean focused) {
        this.focused = focused;
        if (!focused) {
            clearSelection();
            draggingSelection = false;
            backspaceHeld = false;
        }
    }

    private void processBackspaceRepeat() {
        if (!focused || !backspaceHeld || value.isEmpty()) {
            if (value.isEmpty()) backspaceHeld = false;
            return;
        }

        long now = System.currentTimeMillis();
        long held = now - backspaceHeldSince;

        if (held < BACKSPACE_INITIAL_DELAY) return;

        long delay;
        if (backspaceRepeatCount < 5) {
            delay = 55;
        } else if (backspaceRepeatCount < 15) {
            delay = 35;
        } else if (backspaceRepeatCount < 30) {
            delay = 20;
        } else {
            delay = 12;
        }

        if (now - lastBackspaceRepeat >= delay) {
            if (backspaceCtrl) {
                deleteWordBackwards();
            } else {
                deleteBackwards();
            }
            lastBackspaceRepeat = now;
            backspaceRepeatCount++;
        }
    }

    private static void ensureFonts() {
        if (fontSmall == null) {
            fun.nightvisuals.render.font.UIFont.init();
        }
    }

    public void render(DrawContext context, float x, float y, float w, float h, float alpha) {
        ensureFonts();
        if (fontSmall == null) return;

        processBackspaceRepeat();

        MatrixStack matrices = context.getMatrices();
        RenderContext ctx = Render.ctx(matrices);

        int accent = GuiStyle.accent();
        int boxBg = focused ? GuiStyle.cardHover() : GuiStyle.card();
        int border = focused ? ColorUtils.withAlpha(accent, (int) (alpha * 180f))
                : ColorUtils.withAlpha(ClientColor.getBorderColor(), (int) (alpha * 160f));

        ShaderRenderer.drawRounded(ctx, x, y, w, h, 6f, ColorUtils.withAlpha(boxBg, (int) (alpha * 255f)));
        ShaderRenderer.drawRoundedWithBorder(ctx, x, y, w, h, 6f, ColorUtils.TRANSPARENT, 0.9f, border);

        if (focused) {
            GlowRenderer.drawSoft(ctx, x - 1f, y - 1f, w + 2f, h + 2f, 7f,
                    ColorUtils.withAlpha(accent, (int) (alpha * 45f)), 4f);
        }

        String txt = value.isEmpty() && !focused ? placeholder : value;
        int col = value.isEmpty() && !focused ? GuiStyle.textMuted() : GuiStyle.text();

        float scale = 0.75f;
        float fontHeight = fontSmall.getHeight();
        float textY = (h - (fontHeight * scale)) / 2f;

        matrices.push();
        matrices.translate(x + 5, y + textY, 0);
        matrices.scale(scale, scale, 1f);

        if (hasSelection() && focused) {
            int selMin = Math.min(selectionStart, selectionEnd);
            int selMax = Math.max(selectionStart, selectionEnd);
            float selX = fontSmall.getWidth(value.substring(0, selMin));
            float selW = fontSmall.getWidth(value.substring(selMin, selMax));
            Render.rect(matrices, selX, 0, selW, fontHeight, Render.reAlpha(accent, alpha * 0.24f));
        }

        fontSmall.draw(context, txt, 0, -1f, Render.reAlpha(col, alpha));

        if (focused && !hasSelection() && (System.currentTimeMillis() / 500) % 2 == 0) {
            float cursorX = fontSmall.getWidth(value.substring(0, caret));
            Render.rect(matrices, cursorX, 0, 1f, fontHeight, Render.reAlpha(accent, alpha));
        }

        matrices.pop();
    }

    public boolean mouseClicked(double mx, double my, float x, float y, float w, float h) {
        boolean inside = mx >= x && mx <= x + w && my >= y && my <= y + h;
        long now = System.currentTimeMillis();
        setFocused(inside);
        if (inside) {
            int clickedCaret = getCaretIndex(mx, x);
            if (now - lastClickTime <= DOUBLE_CLICK_DELAY) {
                selectAll();
                dragAnchor = 0;
            } else {
                caret = clickedCaret;
                dragAnchor = clickedCaret;
                clearSelection();
            }
            draggingSelection = true;
            lastClickTime = now;
        } else {
            draggingSelection = false;
        }
        return inside;
    }

    public boolean mouseDragged(double mx, double my, int button, float x, float y, float w, float h) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT || !focused || !draggingSelection) {
            return false;
        }
        int dragCaret = getCaretIndex(mx, x);
        caret = dragCaret;
        selectionStart = dragAnchor;
        selectionEnd = dragCaret;
        return true;
    }

    public boolean keyPressed(int key, int modifiers) {
        if (!focused) return false;
        boolean ctrl = (modifiers & GLFW.GLFW_MOD_CONTROL) != 0;
        boolean shift = (modifiers & GLFW.GLFW_MOD_SHIFT) != 0;

        if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER) {
            setFocused(false);
            return true;
        }
        if (ctrl && key == GLFW.GLFW_KEY_A) {
            selectAll();
            return true;
        }
        if (ctrl && key == GLFW.GLFW_KEY_C) {
            String selected = getSelectedText();
            MinecraftClient.getInstance().keyboard.setClipboard(selected.isEmpty() ? value : selected);
            return true;
        }
        if (ctrl && key == GLFW.GLFW_KEY_V) {
            String clip = MinecraftClient.getInstance().keyboard.getClipboard();
            if (clip != null) {
                recordUndoState();
                replaceSelectionOrInsert(applyFilter(clip));
            }
            clearSelection();
            return true;
        }
        if (ctrl && key == GLFW.GLFW_KEY_X) {
            String selected = getSelectedText();
            if (!selected.isEmpty()) {
                MinecraftClient.getInstance().keyboard.setClipboard(selected);
                recordUndoState();
                deleteSelection();
            } else if (!value.isEmpty()) {
                MinecraftClient.getInstance().keyboard.setClipboard(value);
                recordUndoState();
                clear();
            }
            return true;
        }
        if (ctrl && key == GLFW.GLFW_KEY_Z) {
            String current = value;
            setValue(undoValue);
            undoValue = current;
            return true;
        }
        if (key == GLFW.GLFW_KEY_BACKSPACE) {
            if (!backspaceHeld) {
                recordUndoState();
                backspaceCtrl = ctrl;
                if (ctrl) {
                    deleteWordBackwards();
                } else {
                    deleteBackwards();
                }
                backspaceHeld = true;
                backspaceHeldSince = System.currentTimeMillis();
                lastBackspaceRepeat = System.currentTimeMillis();
                backspaceRepeatCount = 0;
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_DELETE) {
            if (hasSelection()) {
                recordUndoState();
                deleteSelection();
            } else if (caret < value.length()) {
                recordUndoState();
                value = value.substring(0, caret) + value.substring(caret + 1);
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_LEFT) {
            int target = ctrl ? findWordBoundaryLeft() : caret - 1;
            moveCaret(target);
            return true;
        }
        if (key == GLFW.GLFW_KEY_RIGHT) {
            int target = ctrl ? findWordBoundaryRight() : caret + 1;
            moveCaret(target);
            return true;
        }
        if (key == GLFW.GLFW_KEY_HOME) {
            moveCaret(0);
            return true;
        }
        if (key == GLFW.GLFW_KEY_END) {
            moveCaret(value.length());
            return true;
        }

        return false;
    }

    public boolean keyReleased(int key) {
        if (key == GLFW.GLFW_KEY_BACKSPACE) {
            backspaceHeld = false;
            backspaceRepeatCount = 0;
            return focused;
        }
        return false;
    }

    public void mouseReleased(int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            draggingSelection = false;
            if (selectionStart == selectionEnd) {
                clearSelection();
            }
        }
    }

    public boolean charTyped(char c) {
        if (!focused) return false;
        String ch = applyFilter(String.valueOf(c));
        if (ch.isEmpty()) return true;
        recordUndoState();
        replaceSelectionOrInsert(ch);
        return true;
    }

    private String applyFilter(String input) {
        return switch (filter) {
            case ASCII_ONLY -> input.replaceAll("[^a-zA-Z0-9 _\\-]", "");
            case HEX_COLOR -> sanitizeHex(input);
            case ALL -> input;
        };
    }

    private String sanitizeValue(String input) {
        return applyFilter(input == null ? "" : input);
    }

    private String sanitizeHex(String input) {
        String filtered = input == null ? "" : input.toUpperCase().replaceAll("[^#0-9A-F]", "");
        if (filtered.isEmpty()) return "";
        if (!filtered.startsWith("#")) {
            filtered = "#" + filtered.replace("#", "");
        } else {
            filtered = "#" + filtered.substring(1).replace("#", "");
        }
        return filtered.length() > 9 ? filtered.substring(0, 9) : filtered;
    }

    private void selectAll() {
        selectionStart = 0;
        selectionEnd = value.length();
        caret = value.length();
    }

    private void clearSelection() {
        selectionStart = caret;
        selectionEnd = caret;
    }

    private boolean hasSelection() {
        return selectionStart != selectionEnd;
    }

    private String getSelectedText() {
        if (!hasSelection()) return "";
        int min = Math.min(selectionStart, selectionEnd);
        int max = Math.max(selectionStart, selectionEnd);
        return value.substring(min, max);
    }

    private void deleteSelection() {
        if (!hasSelection()) return;
        int min = Math.min(selectionStart, selectionEnd);
        int max = Math.max(selectionStart, selectionEnd);
        value = value.substring(0, min) + value.substring(max);
        caret = min;
        clearSelection();
    }

    private void replaceSelectionOrInsert(String text) {
        String filtered = sanitizeValue(text);
        if (hasSelection()) {
            int min = Math.min(selectionStart, selectionEnd);
            int max = Math.max(selectionStart, selectionEnd);
            value = value.substring(0, min) + filtered + value.substring(max);
            caret = min + filtered.length();
        } else {
            value = value.substring(0, caret) + filtered + value.substring(caret);
            caret += filtered.length();
        }
        value = sanitizeValue(value);
        caret = Math.max(0, Math.min(value.length(), caret));
        clearSelection();
    }

    private void deleteBackwards() {
        if (hasSelection()) { deleteSelection(); return; }
        if (caret <= 0 || value.isEmpty()) return;
        value = value.substring(0, caret - 1) + value.substring(caret);
        caret--;
        clearSelection();
    }

    private void deleteWordBackwards() {
        if (hasSelection()) { deleteSelection(); return; }
        if (caret <= 0 || value.isEmpty()) return;
        int target = caret - 1;
        while (target > 0 && value.charAt(target) == ' ') target--;
        while (target > 0 && value.charAt(target - 1) != ' ') target--;
        value = value.substring(0, target) + value.substring(caret);
        caret = target;
        clearSelection();
    }

    private int findWordBoundaryLeft() {
        if (caret <= 0) return 0;
        int pos = caret - 1;
        while (pos > 0 && value.charAt(pos) == ' ') pos--;
        while (pos > 0 && value.charAt(pos - 1) != ' ') pos--;
        return pos;
    }

    private int findWordBoundaryRight() {
        if (caret >= value.length()) return value.length();
        int pos = caret;
        while (pos < value.length() && value.charAt(pos) != ' ') pos++;
        while (pos < value.length() && value.charAt(pos) == ' ') pos++;
        return pos;
    }

    private void recordUndoState() {
        undoValue = value;
    }

    private void moveCaret(int targetCaret) {
        caret = Math.max(0, Math.min(value.length(), targetCaret));
        clearSelection();
    }

    private int getCaretIndex(double mouseX, float inputX) {
        double localX = mouseX - (inputX + 5f);
        if (localX <= 0) return 0;
        for (int i = 1; i <= value.length(); i++) {
            float charRight = fontSmall.getWidth(value.substring(0, i)) * 0.75f;
            if (localX < charRight) {
                float charLeft = fontSmall.getWidth(value.substring(0, i - 1)) * 0.75f;
                return (localX - charLeft) < (charRight - localX) ? i - 1 : i;
            }
        }
        return value.length();
    }
}