package fun.nightvisuals.friend;

import fun.nightvisuals.gui.panel.SubPanel;
import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.render.animation.AnimationUtils;
import fun.nightvisuals.gui.utils.GuiScrollHelper;
import fun.nightvisuals.gui.utils.GuiStyle;
import fun.nightvisuals.gui.utils.GuiTextHelper;
import fun.nightvisuals.gui.utils.TextInput;
import fun.nightvisuals.notifications.NotificationManager;
import fun.nightvisuals.render.Render;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static fun.nightvisuals.render.font.UIFont.fontNormal;
import static fun.nightvisuals.render.font.UIFont.fontSmall;

public class FriendPanel implements SubPanel {
    private final TextInput friendInput = new TextInput("Никнейм...", TextInput.Filter.ASCII_ONLY);
    private final AnimationUtils.Spring panelOpenAnim = new AnimationUtils.Spring(120f, 16f);
    private final AnimationUtils.Spring confirmAnim = new AnimationUtils.Spring(130f, 17f);
    private final AnimationUtils.Spring suggestionsAnim = new AnimationUtils.Spring(130f, 17f);

    private final List<String> suggestions = new ArrayList<>();
    private float scrollY;
    private float targetScroll;
    private String pendingRemove;

    private java.util.Set<String> onlinePlayers = java.util.Collections.emptySet();
    private long lastOnlineUpdate = 0;

    private float panelX, panelY, panelW, panelH;

    private static final float HEADER_Y = 10f;
    private static final float INPUT_Y = 36f;
    private static final float INPUT_H = 18f;
    private static final float LIST_Y = 62f;
    private static final float LIST_PAD = 18f;
    private static final float ROW_H = 24f;
    private static final float ROW_GAP = 4f;
    private static final float BTN_H = 12f;
    private static final float BTN_RADIUS = 5f;
    private static final float DEL_W = 48f;
    private static final float BTN_GAP = 3f;
    private static final float ADD_W = 62f;

    @Override
    public void resetAnim() {
        panelOpenAnim.setValue(0f);
        panelOpenAnim.setTarget(1f);
        suggestionsAnim.setValue(0f);
        confirmAnim.setValue(0f);
        scrollY = 0f;
        targetScroll = 0f;
        pendingRemove = null;
        suggestions.clear();
        friendInput.clear();
        friendInput.setFocused(false);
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
        drawSuggestions(context, x + LIST_PAD, y + INPUT_Y + INPUT_H + 4f, mouseX, mouseY, anim);
        drawConfirmOverlay(context, x, y, width, height, mouseX, mouseY, anim);

        matrices.pop();
    }

    private void drawHeader(DrawContext context, float x, float y, int mouseX, int mouseY, float alpha) {
        MatrixStack matrices = context.getMatrices();
        GuiTextHelper.drawLeft(context, fontNormal, "Друзья", x + LIST_PAD, y + HEADER_Y + 4f, 0.68f,
                Render.reAlpha(GuiStyle.text(), alpha));
        GuiTextHelper.drawLeft(context, fontSmall, "Список Ваших добавленных друзей", x + LIST_PAD, y + HEADER_Y + 14f, 0.55f,
                Render.reAlpha(GuiStyle.textMuted(), alpha));

        float inputX = x + LIST_PAD;
        float inputY = y + INPUT_Y;
        float inputW = panelW - LIST_PAD * 2 - ADD_W - 6f;

        friendInput.render(context, inputX, inputY, inputW, INPUT_H, alpha);

        float addX = inputX + inputW + 6f;
        boolean addHovered = isInside(mouseX, mouseY, addX, inputY, ADD_W, INPUT_H);
        GuiStyle.ghostButton(matrices, addX, inputY, ADD_W, INPUT_H, 7f, addHovered, alpha);
        GuiTextHelper.drawCentered(context, fontSmall, "Добавить", addX + ADD_W / 2f, inputY + INPUT_H / 2f, 0.52f,
                Render.reAlpha(addHovered ? GuiStyle.accent() : GuiStyle.text(), alpha));
    }

    private void drawList(DrawContext context, float x, float y, float width, float height, int mouseX, int mouseY, float alpha) {
        MatrixStack matrices = context.getMatrices();
        List<String> friends = FriendManager.getFriends();
        float listY = y + LIST_Y;
        float viewportH = height - LIST_Y - 12f;
        float contentH = friends.size() * (ROW_H + ROW_GAP);
        float maxScroll = Math.max(0f, contentH - viewportH);
        targetScroll = MathHelper.clamp(targetScroll, -maxScroll, 0f);
        scrollY = GuiScrollHelper.smooth(scrollY, targetScroll, 0.18f);

        MinecraftClient mc = MinecraftClient.getInstance();
        long now = System.currentTimeMillis();
        if (now - lastOnlineUpdate > 2000) {
            lastOnlineUpdate = now;
            if (mc.getNetworkHandler() != null) {
                onlinePlayers = mc.getNetworkHandler().getPlayerList().stream()
                        .map(entry -> entry.getProfile().getName().toLowerCase())
                        .collect(java.util.stream.Collectors.toSet());
            } else {
                onlinePlayers = java.util.Collections.emptySet();
            }
        }

        Render.beginScissor(x + LIST_PAD - 2f, listY, width - LIST_PAD * 2 + 4f, viewportH);

        for (int i = 0; i < friends.size(); i++) {
            String friend = friends.get(i);
            float rowY = listY + i * (ROW_H + ROW_GAP) + scrollY;
            if (rowY + ROW_H < listY || rowY > listY + viewportH) continue;

            boolean hovered = isInside(mouseX, mouseY, x + LIST_PAD, rowY, width - LIST_PAD * 2, ROW_H) && pendingRemove == null;

            GuiStyle.slot(matrices, x + LIST_PAD, rowY, width - LIST_PAD * 2, ROW_H, 7f, hovered, alpha);

            boolean online = onlinePlayers.contains(friend.toLowerCase());
            int dotColor = online ? ClientColor.getSuccessColor() : ClientColor.getOfflineColor();
            Render.roundedRect(matrices, x + LIST_PAD + 6f, rowY + ROW_H / 2f - 2.5f, 5f, 5f, 2.5f,
                    Render.reAlpha(dotColor, alpha));

            GuiTextHelper.drawLeft(context, fontSmall, friend, x + LIST_PAD + 16f, rowY + ROW_H / 2f, 0.68f,
                    Render.reAlpha(GuiStyle.text(), alpha));

            float btnY = rowY + (ROW_H - BTN_H) / 2f;
            float btnX = x + width - LIST_PAD - 6f - DEL_W;
            drawMiniButton(context, "Удалить", btnX, btnY, DEL_W, BTN_H, mouseX, mouseY, alpha, true);
        }

        Render.endScissor();

        if (maxScroll > 0.5f) {
            float trackX = x + width - LIST_PAD + 2f;
            float trackY = listY + 2f;
            float trackH = viewportH - 4f;
            float thumbH = Math.max(18f, trackH * (viewportH / (viewportH + maxScroll)));
            float travel = Math.max(1f, trackH - thumbH);
            float progress = MathHelper.clamp(-scrollY / maxScroll, 0f, 1f);
            float thumbY = trackY + travel * progress;
            GuiStyle.thinScrollbar(matrices, trackX, trackY, trackH, thumbY, thumbH, alpha, false);
        }

        if (friends.isEmpty()) {
            GuiTextHelper.drawCentered(context, fontSmall, "Список пуст",
                    x + width / 2f, y + height / 2f + 10f, 0.7f,
                    Render.reAlpha(GuiStyle.textMuted(), alpha));
        }
    }

    private void drawMiniButton(DrawContext context, String label, float x, float y, float w, float h,
                                int mouseX, int mouseY, float alpha, boolean destructive) {
        MatrixStack matrices = context.getMatrices();
        boolean hovered = isInside(mouseX, mouseY, x, y, w, h) && pendingRemove == null;
        if (destructive) {
            GuiStyle.destructiveButton(matrices, x, y, w, h, BTN_RADIUS, hovered, alpha);
        } else {
            GuiStyle.ghostButton(matrices, x, y, w, h, BTN_RADIUS, hovered, alpha);
        }
        GuiTextHelper.drawCentered(context, fontSmall, label, x + w / 2f, y + h / 2f, 0.52f,
                Render.reAlpha(destructive ? ClientColor.getKnobColor() : GuiStyle.text(), alpha));
    }

    private void drawSuggestions(DrawContext context, float x, float y, int mouseX, int mouseY, float alpha) {
        MatrixStack matrices = context.getMatrices();
        suggestionsAnim.setTarget(!suggestions.isEmpty() && friendInput.isFocused() ? 1f : 0f);
        suggestionsAnim.update();
        float anim = suggestionsAnim.getSmoothValue() * alpha;
        if (anim < 0.05f) return;

        float inputW = panelW - LIST_PAD * 2 - ADD_W - 6f;
        float height = suggestions.size() * 15f + 6f;
        GuiStyle.floatingPanel(matrices, x, y, inputW, height, 8f, anim);

        for (int i = 0; i < suggestions.size(); i++) {
            String suggestion = suggestions.get(i);
            float itemY = y + 3f + i * 15f;
            boolean hovered = isInside(mouseX, mouseY, x + 3f, itemY, inputW - 6f, 13f);
            GuiStyle.slot(matrices, x + 3f, itemY, inputW - 6f, 13f, 5f, hovered, anim * 0.9f);
            GuiTextHelper.drawLeft(context, fontSmall, suggestion, x + 8f, itemY + 6.5f, 0.62f,
                    Render.reAlpha(GuiStyle.text(), anim));
        }
    }

    private void drawConfirmOverlay(DrawContext context, float x, float y, float w, float h, int mouseX, int mouseY, float alpha) {
        MatrixStack matrices = context.getMatrices();
        confirmAnim.setTarget(pendingRemove != null ? 1f : 0f);
        confirmAnim.update();
        float anim = confirmAnim.getSmoothValue() * alpha;
        if (anim < 0.01f) return;

        GuiStyle.overlay(matrices, x, y, w, h, anim * 0.85f);

        float boxW = 180f;
        float boxH = 68f;
        float boxX = x + (w - boxW) / 2f;
        float boxY = y + (h - boxH) / 2f;
        GuiStyle.floatingPanel(matrices, boxX, boxY, boxW, boxH, 10f, anim);

        GuiTextHelper.drawCentered(context, fontNormal, "Удалить друга?", boxX + boxW / 2f, boxY + 14f, 0.68f,
                Render.reAlpha(GuiStyle.text(), anim));

        GuiTextHelper.drawCentered(context, fontSmall, pendingRemove, boxX + boxW / 2f, boxY + 32f, 0.58f,
                Render.reAlpha(GuiStyle.textMuted(), anim));

        float btnW = 56f;
        float gap = 8f;
        float totalBtns = btnW * 2 + gap;
        float btnStartX = boxX + (boxW - totalBtns) / 2f;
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

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        float x = panelX;
        float y = panelY;
        float w = panelW;
        float h = panelH;

        if (pendingRemove != null) {
            float boxW = 180f;
            float boxH = 68f;
            float boxX = x + (w - boxW) / 2f;
            float boxY = y + (h - boxH) / 2f;
            float btnW = 56f;
            float gap = 8f;
            float totalBtns = btnW * 2 + gap;
            float btnStartX = boxX + (boxW - totalBtns) / 2f;
            float btnRowY = boxY + boxH - 22f;

            if (isInside(mx, my, btnStartX, btnRowY, btnW, 14f)) {
                FriendManager.removeFriend(pendingRemove);
                NotificationManager.show("Друзья", pendingRemove + " удалён", NotificationManager.Type.ERROR, NotificationManager.Icon.FRIEND);
                pendingRemove = null;
                return true;
            }
            float noX = btnStartX + btnW + gap;
            if (isInside(mx, my, noX, btnRowY, btnW, 14f)) {
                pendingRemove = null;
                return true;
            }
            return true;
        }

        if (!suggestions.isEmpty() && friendInput.isFocused()) {
            float sx = x + LIST_PAD;
            float sy = y + INPUT_Y + INPUT_H + 4f;
            float inputW = panelW - LIST_PAD * 2 - ADD_W - 6f;
            for (int i = 0; i < suggestions.size(); i++) {
                if (isInside(mx, my, sx + 3f, sy + 3f + i * 15f, inputW - 6f, 13f)) {
                    friendInput.setValue(suggestions.get(i));
                    updateSuggestions();
                    return true;
                }
            }
        }

        float inputX = x + LIST_PAD;
        float inputY = y + INPUT_Y;
        float inputW = panelW - LIST_PAD * 2 - ADD_W - 6f;
        friendInput.mouseClicked(mx, my, inputX, inputY, inputW, INPUT_H);

        float addX = inputX + inputW + 6f;
        if (isInside(mx, my, addX, inputY, ADD_W, INPUT_H) && !friendInput.getValue().isEmpty()) {
            String name = friendInput.getValue();
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player != null && name.equalsIgnoreCase(mc.player.getName().getString())) {
                NotificationManager.show("Друзья", "Нельзя добавить себя", NotificationManager.Type.ERROR, NotificationManager.Icon.FRIEND);
                return true;
            }
            if (FriendManager.getFriends().stream().anyMatch(f -> f.equalsIgnoreCase(name))) {
                NotificationManager.show("Друзья", name + " уже в списке", NotificationManager.Type.ERROR, NotificationManager.Icon.FRIEND);
                return true;
            }
            FriendManager.addFriend(name);
            NotificationManager.show("Друзья", name + " добавлен", NotificationManager.Type.SUCCESS, NotificationManager.Icon.FRIEND);
            friendInput.clear();
            updateSuggestions();
            return true;
        }

        List<String> friends = FriendManager.getFriends();
        float listY = y + LIST_Y;
        for (int i = 0; i < friends.size(); i++) {
            float rowY = listY + i * (ROW_H + ROW_GAP) + scrollY;
            float btnY = rowY + (ROW_H - BTN_H) / 2f;
            float btnX = x + w - LIST_PAD - 6f - DEL_W;
            if (isInside(mx, my, btnX, btnY, DEL_W, BTN_H)) {
                pendingRemove = friends.get(i);
                return true;
            }
        }

        return isInside(mx, my, x, y, w, h);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            pendingRemove = null;
            friendInput.setFocused(false);
            return true;
        }

        if (friendInput.isFocused()) {
            if (keyCode == GLFW.GLFW_KEY_ENTER && !friendInput.getValue().isEmpty()) {
                String name = friendInput.getValue();
                MinecraftClient mc = MinecraftClient.getInstance();
                if (mc.player != null && name.equalsIgnoreCase(mc.player.getName().getString())) {
                    NotificationManager.show("Друзья", "Нельзя добавить себя", NotificationManager.Type.ERROR, NotificationManager.Icon.FRIEND);
                    friendInput.clear();
                    friendInput.setFocused(false);
                    return true;
                }
                if (FriendManager.getFriends().stream().anyMatch(f -> f.equalsIgnoreCase(name))) {
                    NotificationManager.show("Друзья", name + " уже в списке", NotificationManager.Type.ERROR, NotificationManager.Icon.FRIEND);
                    friendInput.clear();
                    friendInput.setFocused(false);
                    return true;
                }
                FriendManager.addFriend(name);
                NotificationManager.show("Друзья", name + " добавлен", NotificationManager.Type.SUCCESS, NotificationManager.Icon.FRIEND);
                friendInput.clear();
                friendInput.setFocused(false);
                updateSuggestions();
                return true;
            }

            friendInput.keyPressed(keyCode, modifiers);
            updateSuggestions();
            return true;
        }
        return false;
    }

    @Override
    public boolean keyReleased(int keyCode) {
        friendInput.keyReleased(keyCode);
        return false;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (friendInput.isFocused() && chr != 8) {
            friendInput.charTyped(chr);
            updateSuggestions();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        if (pendingRemove == null && isInside(mx, my, panelX, panelY, panelW, panelH)) {
            float viewportH = panelH - LIST_Y - 12f;
            float contentH = FriendManager.getFriends().size() * (ROW_H + ROW_GAP);
            float maxScroll = Math.max(0f, contentH - viewportH);
            targetScroll = GuiScrollHelper.wheel(targetScroll, amount, 24f, -maxScroll, 0f);
            return true;
        }
        return false;
    }

    private void updateSuggestions() {
        MinecraftClient mc = MinecraftClient.getInstance();
        String value = friendInput.getValue();
        if (value.isEmpty() || mc.getNetworkHandler() == null) {
            suggestions.clear();
            return;
        }

        String lower = value.toLowerCase();
        suggestions.clear();
        suggestions.addAll(mc.getNetworkHandler().getPlayerList().stream()
                .map(entry -> entry.getProfile().getName())
                .filter(name -> name.toLowerCase().startsWith(lower) && !name.equalsIgnoreCase(value))
                .distinct()
                .limit(5)
                .collect(Collectors.toList()));
    }

    private boolean isInside(double mx, double my, float x, float y, float w, float h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
}


