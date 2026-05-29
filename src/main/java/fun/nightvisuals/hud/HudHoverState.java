package fun.nightvisuals.hud;

import fun.nightvisuals.client.util.CursorManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.util.math.MathHelper;

public class HudHoverState {

    private float hoverProgress = 0f;
    private boolean hovered = false;

    private static final float HOVER_SPEED = 0.15f;

    public boolean update(HudElement element, double mouseX, double mouseY) {
        MinecraftClient mc = MinecraftClient.getInstance();
        boolean inEditMode = mc != null && mc.currentScreen instanceof ChatScreen;

        boolean nowHovered = inEditMode && element.isHovered(mouseX, mouseY);

        if (nowHovered != hovered) {
            hovered = nowHovered;
        }
        if (hovered) {
            CursorManager.requestHover(true);
        }

        float target = hovered ? 1f : 0f;
        hoverProgress = MathHelper.lerp(HOVER_SPEED, hoverProgress, target);
        if (hoverProgress < 0.01f) hoverProgress = 0f;
        if (hoverProgress > 0.99f) hoverProgress = 1f;

        return hovered;
    }

    public float getProgress() {
        return hoverProgress;
    }

    public float getScale(float maxScaleBoost) {
        return 1f + hoverProgress * maxScaleBoost;
    }

    public float getHighlightAlpha(float maxAlpha) {
        return hoverProgress * maxAlpha;
    }

    public float getLiftOffset(float maxLift) {
        return -hoverProgress * maxLift;
    }

    public boolean isHovered() {
        return hovered;
    }
}