package fun.nightvisuals.event.impl;

import fun.nightvisuals.event.Event;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;

public class EventRenderWorld extends Event {
    private final MatrixStack matrixStack;
    private final float partialTicks;
    private final Vec3d cameraPos;

    public EventRenderWorld(MatrixStack matrixStack, float partialTicks, Vec3d cameraPos) {
        this.matrixStack = matrixStack;
        this.partialTicks = partialTicks;
        this.cameraPos = cameraPos;
    }

    public MatrixStack getMatrixStack() { return matrixStack; }
    public float getPartialTicks() { return partialTicks; }
    public Vec3d getCameraPos() { return cameraPos; }
}
