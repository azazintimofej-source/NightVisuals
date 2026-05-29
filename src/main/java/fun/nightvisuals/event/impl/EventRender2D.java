package fun.nightvisuals.event.impl;

import fun.nightvisuals.event.Event;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;

public class EventRender2D extends Event {
    private final DrawContext context;
    private final float partialTicks;
    private final int scaledWidth;
    private final int scaledHeight;

    public EventRender2D(DrawContext context, float partialTicks, int scaledWidth, int scaledHeight) {
        this.context = context;
        this.partialTicks = partialTicks;
        this.scaledWidth = scaledWidth;
        this.scaledHeight = scaledHeight;
    }

    public DrawContext getContext() {
        return context;
    }

    public MatrixStack getMatrixStack() {
        return context.getMatrices();
    }

    public float getPartialTicks() {
        return partialTicks;
    }

    public int getScaledWidth() {
        return scaledWidth;
    }

    public int getScaledHeight() {
        return scaledHeight;
    }
}
