package fun.nightvisuals.binds;

import fun.nightvisuals.gui.panel.SubPanel;
import fun.nightvisuals.gui.utils.GuiScrollHelper;
import fun.nightvisuals.gui.utils.GuiStyle;
import fun.nightvisuals.gui.utils.GuiTextHelper;
import fun.nightvisuals.gui.utils.TextInput;
import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.notifications.NotificationManager;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.animation.AnimationUtils;
import fun.nightvisuals.render.input.KeyNameHelper;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.List;

import static fun.nightvisuals.render.font.UIFont.fontNormal;
import static fun.nightvisuals.render.font.UIFont.fontSmall;

public class BindPanel implements SubPanel {
    private final TextInput cmdInput = new TextInput("Команда...", TextInput.Filter.ALL);
    private final TextInput editCmdInput = new TextInput("Команда...", TextInput.Filter.ALL);
    private final AnimationUtils.Spring panelOpenAnim = new AnimationUtils.Spring(120f, 16f);
    private final AnimationUtils.Spring modalAnim = new AnimationUtils.Spring(130f, 17f);
    private final AnimationUtils.Spring confirmAnim = new AnimationUtils.Spring(130f, 17f);

    private boolean modalOpen;
    private int modalKey = -1;
    private boolean typingKey;
    private int rebindingIndex = -1;
    private int editingCommandIndex = -1;
    private float scroll;
    private float targetScroll;

    private int pendingDeleteIndex = -1;

    private float panelX, panelY, panelW, panelH;

    private static final float HEADER_Y = 10f;
    private static final float LIST_Y = 36f;
    private static final float LIST_PAD = 18f;
    private static final float ROW_H = 24f;
    private static final float ROW_GAP = 4f;
    private static final float BTN_H = 12f;
    private static final float BTN_RADIUS = 5f;
    private static final float DEL_W = 48f;
    private static final float ADD_W = 62f;

    @Override
    public void resetAnim() {
        panelOpenAnim.setValue(0f);
        panelOpenAnim.setTarget(1f);
        modalAnim.setValue(0f);
        confirmAnim.setValue(0f);
        scroll = 0f;
        targetScroll = 0f;
        rebindingIndex = -1;
        editingCommandIndex = -1;
        pendingDeleteIndex = -1;
        closeModal();
    }

    @Override
    public void render(DrawContext context, float x, float y, float width, float height, int mouseX, int mouseY, float alpha) {
        MatrixStack matrices = context.getMatrices();
        panelX = x;
        panelY = y;
        panelW = width;
        panelH = height;

        panelOpenAnim.update();
        float anim = panelOpenAnim.getSmoothValue() * alpha;

        matrices.push();
        matrices.translate(0, (1f - anim) * 12f, 0);

        drawHeader(context, x, y, mouseX, mouseY, anim);
        drawList(context, x, y, width, height, mouseX, mouseY, anim);
        drawModal(context, x, y, width, height, mouseX, mouseY, anim);
        drawConfirmOverlay(context, x, y, width, height, mouseX, mouseY, anim);

        matrices.pop();
    }

    private void drawHeader(DrawContext context, float x, float y, int mouseX, int mouseY, float alpha) {
        MatrixStack matrices = context.getMatrices();
        GuiTextHelper.drawLeft(context, fontNormal, "Бинды", x + LIST_PAD, y + HEADER_Y + 4f, 0.68f,
                Render.reAlpha(GuiStyle.text(), alpha));
        GuiTextHelper.drawLeft(context, fontSmall, "Бинды на команды/сообщения в чате", x + LIST_PAD, y + HEADER_Y + 14f, 0.55f,
                Render.reAlpha(GuiStyle.textMuted(), alpha));

        float addX = x + panelW - LIST_PAD - ADD_W - 20f;
        float addY = y + HEADER_Y + 2f;
        boolean addHovered = isInside(mouseX, mouseY, addX, addY, ADD_W, 16f) && !modalOpen && pendingDeleteIndex == -1;
        GuiStyle.ghostButton(matrices, addX, addY, ADD_W, 16f, 7f, addHovered, alpha);
        GuiTextHelper.drawCentered(context, fontSmall, "Добавить", addX + ADD_W / 2f, addY + 8f, 0.52f,
                Render.reAlpha(addHovered ? GuiStyle.accent() : GuiStyle.text(), alpha));
    }

    private void drawList(DrawContext context, float x, float y, float width, float height, int mouseX, int mouseY, float alpha) {
        MatrixStack matrices = context.getMatrices();
        List<BindManager.CommandBind> binds = BindManager.getBinds();
        float listY = y + LIST_Y;
        float viewportH = height - LIST_Y - 12f;
        float contentH = binds.size() * (ROW_H + ROW_GAP);
        float maxScroll = Math.max(0f, contentH - viewportH);
        targetScroll = MathHelper.clamp(targetScroll, 0f, maxScroll);
        scroll = GuiScrollHelper.smooth(scroll, targetScroll, 0.18f);

        Render.beginScissor(x + LIST_PAD - 2f, listY, width - LIST_PAD * 2 + 4f, viewportH);

        for (int i = 0; i < binds.size(); i++) {
            BindManager.CommandBind bind = binds.get(i);
            float rowY = listY + i * (ROW_H + ROW_GAP) - scroll;
            if (rowY + ROW_H < listY || rowY > listY + viewportH) continue;

            boolean hovered = isInside(mouseX, mouseY, x + LIST_PAD, rowY, width - LIST_PAD * 2, ROW_H)
                    && !modalOpen && pendingDeleteIndex == -1;

            GuiStyle.slot(matrices, x + LIST_PAD, rowY, width - LIST_PAD * 2, ROW_H, 7f, hovered, alpha);

            boolean isEditingCmd = editingCommandIndex == i;
            if (isEditingCmd) {
                float inputX = x + LIST_PAD + 4f;
                float inputY = rowY + (ROW_H - 14f) / 2f;
                float inputW = width - LIST_PAD * 2 - DEL_W - 60f - 20f;
                editCmdInput.render(context, inputX, inputY, inputW, 14f, alpha);
            } else {
                float cmdAreaW = width - LIST_PAD * 2 - DEL_W - 60f - 20f;
                boolean cmdHovered = isInside(mouseX, mouseY, x + LIST_PAD + 8f, rowY, cmdAreaW, ROW_H)
                        && !modalOpen && pendingDeleteIndex == -1 && rebindingIndex == -1;
                int cmdColor = cmdHovered ? GuiStyle.accent() : GuiStyle.text();
                GuiTextHelper.drawLeft(context, fontSmall, bind.command, x + LIST_PAD + 8f, rowY + ROW_H / 2f, 0.68f,
                        Render.reAlpha(cmdColor, alpha));
            }

            float btnY = rowY + (ROW_H - BTN_H) / 2f;
            float btnX = x + width - LIST_PAD - 6f;

            btnX -= DEL_W;
            drawDeleteButton(context, btnX, btnY, mouseX, mouseY, alpha);

            boolean isRebinding = rebindingIndex == i;
            String keyName = isRebinding ? "..." : getKeyName(bind.key);
            float pillW = Math.max(36f, fontSmall.getWidth(keyName) * 0.52f + 14f);
            btnX -= pillW + 3f;
            boolean pillHovered = isInside(mouseX, mouseY, btnX, btnY, pillW, BTN_H)
                    && !modalOpen && pendingDeleteIndex == -1;
            GuiStyle.ghostButton(matrices, btnX, btnY, pillW, BTN_H, BTN_RADIUS, pillHovered || isRebinding, alpha);
            GuiTextHelper.drawCentered(context, fontSmall, keyName, btnX + pillW / 2f, btnY + BTN_H / 2f, 0.52f,
                    Render.reAlpha(isRebinding ? GuiStyle.textMuted() : GuiStyle.accent(), alpha));
        }

        Render.endScissor();

        if (maxScroll > 0.5f) {
            float trackX = x + width - LIST_PAD + 2f;
            float trackY = listY + 2f;
            float trackH = viewportH - 4f;
            float thumbH = Math.max(18f, trackH * (viewportH / (viewportH + maxScroll)));
            float travel = Math.max(1f, trackH - thumbH);
            float progress = MathHelper.clamp(scroll / maxScroll, 0f, 1f);
            float thumbY = trackY + travel * progress;
            GuiStyle.thinScrollbar(matrices, trackX, trackY, trackH, thumbY, thumbH, alpha, false);
        }

        if (binds.isEmpty()) {
            GuiTextHelper.drawCentered(context, fontSmall, "Биндов пока нет",
                    x + width / 2f, y + height / 2f + 10f, 0.7f,
                    Render.reAlpha(GuiStyle.textMuted(), alpha));
        }
    }

    private void drawDeleteButton(DrawContext context, float x, float y, int mouseX, int mouseY, float alpha) {
        MatrixStack matrices = context.getMatrices();
        boolean hovered = isInside(mouseX, mouseY, x, y, DEL_W, BTN_H) && !modalOpen && pendingDeleteIndex == -1;
        GuiStyle.destructiveButton(matrices, x, y, DEL_W, BTN_H, BTN_RADIUS, hovered, alpha);
        GuiTextHelper.drawCentered(context, fontSmall, "Удалить", x + DEL_W / 2f, y + BTN_H / 2f, 0.52f,
                Render.reAlpha(ClientColor.getKnobColor(), alpha));
    }

    private void drawModal(DrawContext context, float x, float y, float w, float h, int mouseX, int mouseY, float alpha) {
        MatrixStack matrices = context.getMatrices();
        modalAnim.setTarget(modalOpen ? 1f : 0f);
        modalAnim.update();
        float anim = modalAnim.getSmoothValue() * alpha;
        if (anim < 0.01f) return;

        GuiStyle.overlay(matrices, x, y, w, h, anim * 0.85f);

        float boxW = w - 48f;
        float boxH = 100f;
        float boxX = x + (w - boxW) / 2f;
        float boxY = y + (h - boxH) / 2f;
        GuiStyle.floatingPanel(matrices, boxX, boxY, boxW, boxH, 10f, anim);

        GuiTextHelper.drawLeft(context, fontNormal, "Новый бинд", boxX + 14f, boxY + 14f, 0.68f,
                Render.reAlpha(GuiStyle.text(), anim));

        cmdInput.render(context, boxX + 14f, boxY + 30f, boxW - 28f, 16f, anim);

        float keySelectorY = boxY + 52f;
        boolean keyHovered = isInside(mouseX, mouseY, boxX + 14f, keySelectorY, boxW - 28f, 16f);
        GuiStyle.ghostButton(matrices, boxX + 14f, keySelectorY, boxW - 28f, 16f, 6f, keyHovered || typingKey, anim);

        String keyText = typingKey ? "Нажмите клавишу..." : (modalKey == -1 ? "Выбрать клавишу" : getKeyName(modalKey));
        GuiTextHelper.drawLeft(context, fontSmall, keyText, boxX + 20f, keySelectorY + 8f, 0.58f,
                Render.reAlpha(typingKey ? GuiStyle.accent() : GuiStyle.textMuted(), anim));

        float btnRowY = boxY + boxH - 20f;
        float btnW = 56f;

        boolean cancelHovered = isInside(mouseX, mouseY, boxX + 14f, btnRowY, btnW, 14f);
        GuiStyle.ghostButton(matrices, boxX + 14f, btnRowY, btnW, 14f, BTN_RADIUS, cancelHovered, anim);
        GuiTextHelper.drawCentered(context, fontSmall, "Отмена", boxX + 14f + btnW / 2f, btnRowY + 7f, 0.52f,
                Render.reAlpha(GuiStyle.text(), anim));

        boolean canAdd = !cmdInput.getValue().isEmpty() && modalKey != -1;
        boolean addHovered = isInside(mouseX, mouseY, boxX + boxW - btnW - 14f, btnRowY, btnW, 14f) && canAdd;
        if (canAdd) {
            GuiStyle.ghostButton(matrices, boxX + boxW - btnW - 14f, btnRowY, btnW, 14f, BTN_RADIUS, addHovered, anim);
        } else {
            GuiStyle.ghostButton(matrices, boxX + boxW - btnW - 14f, btnRowY, btnW, 14f, BTN_RADIUS, false, anim * 0.5f);
        }
        GuiTextHelper.drawCentered(context, fontSmall, "Создать",
                boxX + boxW - btnW / 2f - 14f, btnRowY + 7f, 0.52f,
                Render.reAlpha(canAdd ? (addHovered ? GuiStyle.accent() : GuiStyle.text()) : GuiStyle.textMuted(), anim));
    }

    private void drawConfirmOverlay(DrawContext context, float x, float y, float w, float h, int mouseX, int mouseY, float alpha) {
        MatrixStack matrices = context.getMatrices();
        confirmAnim.setTarget(pendingDeleteIndex >= 0 ? 1f : 0f);
        confirmAnim.update();
        float anim = confirmAnim.getSmoothValue() * alpha;
        if (anim < 0.01f) return;

        List<BindManager.CommandBind> binds = BindManager.getBinds();
        String cmdName = (pendingDeleteIndex >= 0 && pendingDeleteIndex < binds.size())
                ? binds.get(pendingDeleteIndex).command : "";

        GuiStyle.overlay(matrices, x, y, w, h, anim * 0.85f);

        float boxW = 180f;
        float boxH = 68f;
        float boxX = x + (w - boxW) / 2f;
        float boxY = y + (h - boxH) / 2f;
        GuiStyle.floatingPanel(matrices, boxX, boxY, boxW, boxH, 10f, anim);

        GuiTextHelper.drawCentered(context, fontNormal, "Удалить бинд?", boxX + boxW / 2f, boxY + 14f, 0.68f,
                Render.reAlpha(GuiStyle.text(), anim));
        GuiTextHelper.drawCentered(context, fontSmall, cmdName, boxX + boxW / 2f, boxY + 32f, 0.58f,
                Render.reAlpha(GuiStyle.textMuted(), anim));

        float btnW = 56f;
        float gap = 8f;
        float totalButtonsWidth = btnW * 2 + gap;
        float btnStartX = boxX + (boxW - totalButtonsWidth) / 2f;
        float btnRowY = boxY + boxH - 22f;

        boolean yesHovered = isInside(mouseX, mouseY, btnStartX, btnRowY, btnW, 14f);
        GuiStyle.ghostButton(matrices, btnStartX, btnRowY, btnW, 14f, BTN_RADIUS, yesHovered, anim);
        GuiTextHelper.drawCentered(context, fontSmall, "Да", btnStartX + btnW / 2f, btnRowY + 7f, 0.52f,
                Render.reAlpha(GuiStyle.text(), anim));

        float noX = btnStartX + btnW + gap;
        boolean noHovered = isInside(mouseX, mouseY, noX, btnRowY, btnW, 14f);
        GuiStyle.ghostButton(matrices, noX, btnRowY, btnW, 14f, BTN_RADIUS, noHovered, anim);
        GuiTextHelper.drawCentered(context, fontSmall, "Нет", noX + btnW / 2f, btnRowY + 7f, 0.52f,
                Render.reAlpha(noHovered ? ClientColor.getKnobColor() : GuiStyle.text(), anim));
    }

    private void finishEditingCommand() {
        if (editingCommandIndex >= 0) {
            List<BindManager.CommandBind> binds = BindManager.getBinds();
            if (editingCommandIndex < binds.size()) {
                String newCmd = editCmdInput.getValue().trim();
                if (!newCmd.isEmpty()) {
                    String oldCmd = binds.get(editingCommandIndex).command;
                    binds.get(editingCommandIndex).command = newCmd;
                    BindManager.save();
                    if (!oldCmd.equals(newCmd)) {
                        NotificationManager.show("Бинд", oldCmd + " → " + newCmd, NotificationManager.Type.INFO);
                    }
                }
            }
            editingCommandIndex = -1;
            editCmdInput.clear();
            editCmdInput.setFocused(false);
        }
    }

    private void cancelEditingCommand() {
        editingCommandIndex = -1;
        editCmdInput.clear();
        editCmdInput.setFocused(false);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        float x = panelX;
        float y = panelY;
        float w = panelW;
        float h = panelH;

        if (pendingDeleteIndex >= 0) {
            float boxW = 180f;
            float boxH = 68f;
            float boxX = x + (w - boxW) / 2f;
            float boxY = y + (h - boxH) / 2f;
            float btnW = 56f;
            float gap = 8f;
            float totalButtonsWidth = btnW * 2 + gap;
            float btnStartX = boxX + (boxW - totalButtonsWidth) / 2f;
            float btnRowY = boxY + boxH - 22f;

            if (isInside(mx, my, btnStartX, btnRowY, btnW, 14f)) {
                List<BindManager.CommandBind> binds = BindManager.getBinds();
                if (pendingDeleteIndex < binds.size()) {
                    String cmd = binds.get(pendingDeleteIndex).command;
                    BindManager.remove(pendingDeleteIndex);
                    NotificationManager.show("Бинд", cmd + " удалён", NotificationManager.Type.ERROR);
                }
                pendingDeleteIndex = -1;
                rebindingIndex = -1;
                return true;
            }
            float noX = btnStartX + btnW + gap;
            if (isInside(mx, my, noX, btnRowY, btnW, 14f)) {
                pendingDeleteIndex = -1;
                return true;
            }
            return true;
        }

        if (modalOpen) {
            float boxW = w - 48f;
            float boxH = 100f;
            float boxX = x + (w - boxW) / 2f;
            float boxY = y + (h - boxH) / 2f;
            float btnW = 56f;
            float btnRowY = boxY + boxH - 20f;

            if (cmdInput.mouseClicked(mx, my, boxX + 14f, boxY + 30f, boxW - 28f, 16f)) {
                typingKey = false;
                return true;
            }

            float keySelectorY = boxY + 52f;
            if (isInside(mx, my, boxX + 14f, keySelectorY, boxW - 28f, 16f)) {
                typingKey = true;
                cmdInput.setFocused(false);
                return true;
            }

            if (isInside(mx, my, boxX + 14f, btnRowY, btnW, 14f)) {
                closeModal();
                return true;
            }

            if (isInside(mx, my, boxX + boxW - btnW - 14f, btnRowY, btnW, 14f)) {
                if (!cmdInput.getValue().isEmpty() && modalKey != -1) {
                    BindManager.add(cmdInput.getValue(), modalKey);
                    NotificationManager.show("Бинд", cmdInput.getValue() + " → " + getKeyName(modalKey), NotificationManager.Type.SUCCESS);
                    closeModal();
                }
                return true;
            }

            typingKey = false;
            cmdInput.setFocused(false);
            return true;
        }

        float addX = x + panelW - LIST_PAD - ADD_W - 20f;
        float addY = y + HEADER_Y + 2f;
        if (isInside(mx, my, addX, addY, ADD_W, 16f)) {
            finishEditingCommand();
            openModal();
            return true;
        }

        List<BindManager.CommandBind> binds = BindManager.getBinds();
        float listY = y + LIST_Y;
        for (int i = 0; i < binds.size(); i++) {
            float rowY = listY + i * (ROW_H + ROW_GAP) - scroll;
            float btnY = rowY + (ROW_H - BTN_H) / 2f;
            float btnX = x + w - LIST_PAD - 6f;

            btnX -= DEL_W;
            if (isInside(mx, my, btnX, btnY, DEL_W, BTN_H)) {
                finishEditingCommand();
                pendingDeleteIndex = i;
                rebindingIndex = -1;
                return true;
            }

            String keyName = getKeyName(binds.get(i).key);
            float pillW = Math.max(36f, fontSmall.getWidth(keyName) * 0.52f + 14f);
            btnX -= pillW + 3f;
            if (isInside(mx, my, btnX, btnY, pillW, BTN_H)) {
                finishEditingCommand();
                rebindingIndex = i;
                return true;
            }

            float cmdAreaX = x + LIST_PAD + 4f;
            float cmdAreaW = w - LIST_PAD * 2 - DEL_W - 60f - 20f;
            if (isInside(mx, my, cmdAreaX, rowY, cmdAreaW, ROW_H)) {
                if (editingCommandIndex >= 0 && editingCommandIndex != i) {
                    finishEditingCommand();
                }
                if (editingCommandIndex == i) {
                    editCmdInput.mouseClicked(mx, my, cmdAreaX, rowY + (ROW_H - 14f) / 2f, cmdAreaW, 14f);
                } else {
                    editingCommandIndex = i;
                    editCmdInput.clear();
                    editCmdInput.setValue(binds.get(i).command);
                    editCmdInput.setFocused(true);
                    rebindingIndex = -1;
                }
                return true;
            }
        }

        if (editingCommandIndex >= 0) {
            finishEditingCommand();
        }

        return isInside(mx, my, x, y, w, h);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (pendingDeleteIndex >= 0) { pendingDeleteIndex = -1; return true; }
            if (editingCommandIndex >= 0) { cancelEditingCommand(); return true; }
            if (rebindingIndex >= 0) { rebindingIndex = -1; return true; }
            if (typingKey) { typingKey = false; return true; }
        }

        if (rebindingIndex >= 0) {
            List<BindManager.CommandBind> binds = BindManager.getBinds();
            if (rebindingIndex < binds.size()) {
                binds.get(rebindingIndex).key = keyCode;
                BindManager.save();
                NotificationManager.show("Бинд", "Клавиша → " + getKeyName(keyCode), NotificationManager.Type.INFO);
            }
            rebindingIndex = -1;
            return true;
        }

        if (editingCommandIndex >= 0 && editCmdInput.isFocused()) {
            if (keyCode == GLFW.GLFW_KEY_ENTER) { finishEditingCommand(); return true; }
            editCmdInput.keyPressed(keyCode, modifiers);
            return true;
        }

        if (typingKey) {
            modalKey = keyCode;
            typingKey = false;
            return true;
        }

        if (cmdInput.isFocused()) {
            if (keyCode == GLFW.GLFW_KEY_ENTER && !cmdInput.getValue().isEmpty()) {
                cmdInput.setFocused(false);
                return true;
            }
            cmdInput.keyPressed(keyCode, modifiers);
            return true;
        }

        return false;
    }

    @Override
    public boolean keyReleased(int keyCode) {
        if (editingCommandIndex >= 0 && editCmdInput.isFocused()) {
            return editCmdInput.keyReleased(keyCode);
        }
        return cmdInput.keyReleased(keyCode);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (editingCommandIndex >= 0 && editCmdInput.isFocused() && chr != 8) {
            editCmdInput.charTyped(chr);
            return true;
        }
        if (cmdInput.isFocused() && chr != 8) {
            cmdInput.charTyped(chr);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        if (!modalOpen && pendingDeleteIndex == -1 && isInside(mx, my, panelX, panelY, panelW, panelH)) {
            float viewportH = panelH - LIST_Y - 12f;
            float contentH = BindManager.getBinds().size() * (ROW_H + ROW_GAP);
            float maxScroll = Math.max(0f, contentH - viewportH);
            targetScroll = GuiScrollHelper.wheel(targetScroll, amount, 22f, 0f, maxScroll);
            return true;
        }
        return false;
    }

    private void openModal() {
        modalOpen = true;
        cmdInput.clear();
        cmdInput.setFocused(true);
        modalKey = -1;
        typingKey = false;
        rebindingIndex = -1;
        editingCommandIndex = -1;
        pendingDeleteIndex = -1;
    }

    private void closeModal() {
        modalOpen = false;
        cmdInput.clear();
        cmdInput.setFocused(false);
        modalKey = -1;
        typingKey = false;
        rebindingIndex = -1;
    }

    private boolean isInside(double mx, double my, double x, double y, double w, double h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private String getKeyName(int key) {
        return KeyNameHelper.getUpperName(key);
    }
}



