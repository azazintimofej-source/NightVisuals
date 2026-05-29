package fun.nightvisuals.event.impl;

import fun.nightvisuals.event.Event;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;

@SuppressWarnings("unused")
public class EventRenderPlayer extends Event {
    private final PlayerEntity player;
    private final MatrixStack matrixStack;
    private final float tickDelta;
    private final float bodyYaw;
    private final float pitch;
    private final int light;

    public EventRenderPlayer(PlayerEntity player, MatrixStack matrixStack, float tickDelta, float bodyYaw, float pitch, int light) {
        this.player = player;
        this.matrixStack = matrixStack;
        this.tickDelta = tickDelta;
        this.bodyYaw = bodyYaw;
        this.pitch = pitch;
        this.light = light;
    }

    // Игрок
    public PlayerEntity getPlayer() { return player; }
    // Матрица
    public MatrixStack getMatrixStack() { return matrixStack; }
    // Тики
    public float getTickDelta() { return tickDelta; }
    // Поворот
    public float getBodyYaw() { return bodyYaw; }
    // Наклон
    public float getPitch() { return pitch; }
    // Свет
    public int getLight() { return light; }
}
