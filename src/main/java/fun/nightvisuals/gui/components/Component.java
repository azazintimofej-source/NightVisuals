package fun.nightvisuals.gui.components;

import fun.nightvisuals.gui.utils.GuiTextHelper;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.animation.AnimationUtils;
import fun.nightvisuals.render.font.UIFont;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;

public abstract class Component {
    private static final long MARQUEE_START_DELAY_MS = 120L;
    private static final long MARQUEE_EDGE_PAUSE_MS = 170L;
    public float x, y, width, height;
    protected float screenX, screenY;
    protected float viewportTop = Float.NEGATIVE_INFINITY;
    protected float viewportBottom = Float.POSITIVE_INFINITY;
    private final AnimationUtils.Spring marqueeOffsetAnim = AnimationUtils.Spring.smooth();
    private boolean marqueeForward = true;
    private boolean marqueeHoveredLastFrame = false;
    private long marqueePauseUntil = 0L;

    public Component(float width, float height) {
        this.width = width;
        this.height = height;
    }

    public abstract void render(DrawContext context, int mouseX, int mouseY, float delta, int alpha, boolean isLight);

    public abstract boolean mouseClicked(double mouseX, double mouseY, int button);

    public boolean onKey(int key, int modifiers) { return false; }

    public boolean onKeyReleased(int key) { return false; }

    public boolean onChar(char c) { return false; }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) { return false; }

    public void mouseReleased(double mouseX, double mouseY, int button) {}

    protected boolean isInside(double mx, double my, float x, float y, float w, float h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    public void setPos(float x, float y) {
        this.x = x;
        this.y = y;
    }

    public void setScreenPos(float screenX, float screenY) {
        this.screenX = screenX;
        this.screenY = screenY;
    }

    public void setViewport(float viewportTop, float viewportBottom) {
        this.viewportTop = viewportTop;
        this.viewportBottom = viewportBottom;
    }

    protected void drawHoverScrollingLabel(DrawContext context, int mouseX, int mouseY, UIFont font, String text,
                                           float labelX, float baselineY, float maxWidth, float scale, int color) {
        if (font == null || text == null || text.isEmpty() || maxWidth <= 1f) {
            return;
        }

        float textWidth = font.getWidth(text) * scale;
        float overflow = textWidth - maxWidth;
        float drawX = labelX;

        if (overflow > 0.5f) {
            boolean hovered = isInside(mouseX, mouseY, labelX, y, maxWidth, height);
            float offset = updateMarqueeOffset(hovered, overflow);
            if (offset > 0.01f) {
                drawX -= offset;
            }

            float clipX = screenX + (labelX - x);
            Render.beginScissor(clipX, screenY, maxWidth, height);
            GuiTextHelper.drawLeft(context, font, text, drawX, baselineY, scale, color);
            Render.endScissor();
            return;
        }

        marqueeOffsetAnim.setValue(0f);
        marqueeOffsetAnim.setTarget(0f);
        marqueeForward = true;
        marqueeHoveredLastFrame = false;
        GuiTextHelper.drawLeft(context, font, text, labelX, baselineY, scale, color);
    }

    private float updateMarqueeOffset(boolean hovered, float overflow) {
        long now = System.currentTimeMillis();
        float current = AnimationUtils.clamp01(marqueeOffsetAnim.getValue());
        marqueeOffsetAnim.setValue(current);

        if (!hovered) {
            marqueeForward = true;
            marqueePauseUntil = now;
            marqueeOffsetAnim.setTarget(0f);
            marqueeOffsetAnim.update();
            marqueeHoveredLastFrame = false;
            return AnimationUtils.clamp(marqueeOffsetAnim.getSmoothValue() * overflow, 0f, overflow);
        }

        if (!marqueeHoveredLastFrame) {
            marqueeForward = true;
            marqueePauseUntil = now + MARQUEE_START_DELAY_MS;
        }

        float edgeThreshold = 0.025f;
        if (now >= marqueePauseUntil) {
            if (marqueeForward) {
                marqueeOffsetAnim.setTarget(1f);
                if (current >= 1f - edgeThreshold) {
                    marqueeForward = false;
                    marqueePauseUntil = now + MARQUEE_EDGE_PAUSE_MS;
                }
            } else {
                marqueeOffsetAnim.setTarget(0f);
                if (current <= edgeThreshold) {
                    marqueeForward = true;
                    marqueePauseUntil = now + MARQUEE_EDGE_PAUSE_MS;
                }
            }
        } else {
            marqueeOffsetAnim.setTarget(current);
        }

        marqueeOffsetAnim.update();
        marqueeHoveredLastFrame = true;
        return AnimationUtils.clamp(marqueeOffsetAnim.getSmoothValue() * overflow, 0f, overflow);
    }
}
