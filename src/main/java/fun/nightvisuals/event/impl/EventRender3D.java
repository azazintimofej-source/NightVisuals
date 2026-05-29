package fun.nightvisuals.event.impl;

import fun.nightvisuals.event.Event;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;

public class EventRender3D extends Event {
    private final MatrixStack matrixStack;
    private final float partialTicks;
    private final Vec3d cameraPos;
    private final boolean isFirstPerson;

    public EventRender3D(MatrixStack matrixStack, float partialTicks, Vec3d cameraPos, boolean isFirstPerson) {
        this.matrixStack = matrixStack;
        this.partialTicks = partialTicks;
        this.cameraPos = cameraPos;
        this.isFirstPerson = isFirstPerson;
    }

    public MatrixStack getMatrixStack() { return matrixStack; }
    public float getPartialTicks() { return partialTicks; }
    public Vec3d getCameraPos() { return cameraPos; }
    public boolean isFirstPerson() { return isFirstPerson; }
}
