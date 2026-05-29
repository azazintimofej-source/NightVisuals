package fun.nightvisuals.render.effects.accessories;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

/**
 * Контекст одного кадра отрисовки аксессуаров для конкретного игрока.
 * Координаты — мировые; {@link #feetY} низ модели, {@link #headY} верх головы.
 */
public final class AccessoryContext {
    public final MatrixStack matrices;
    public final Vec3d camera;
    public final PlayerEntity player;
    public final double x;
    public final double z;
    public final double feetY;
    public final double headY;
    public final float time;
    public final float scale;
    /** Лерпнутый body yaw игрока в градусах — для ориентации 3D-моделей по корпусу. */
    public final float bodyYaw;
    /** Лерпнутый head yaw игрока в градусах — для головных аксессуаров (слежка за головой). */
    public final float headYaw;
    /** Лерпнутый pitch игрока (-90..90) — наклон головы вверх/вниз. */
    public final float headPitch;

    /** Прогресс «врубления» 0..1 текущего аксессуара (ставится модулем перед render). */
    public float appearValue = 1f;

    public AccessoryContext(MatrixStack matrices, Vec3d camera, PlayerEntity player,
                            double x, double z, double feetY, double headY,
                            float time, float scale, float bodyYaw,
                            float headYaw, float headPitch) {
        this.matrices = matrices;
        this.camera = camera;
        this.player = player;
        this.x = x;
        this.z = z;
        this.feetY = feetY;
        this.headY = headY;
        this.time = time;
        this.scale = scale;
        this.bodyYaw = bodyYaw;
        this.headYaw = headYaw;
        this.headPitch = headPitch;
    }

    /** Прогресс анимации «врубления» 0..1 текущего аксессуара. */
    public float appear() { return appearValue; }

    /** 0..1: насколько активно игрок двигается/летит — для усиления взмаха крыльев. */
    public float motion() {
        Vec3d v = player.getVelocity();
        double horiz = Math.sqrt(v.x * v.x + v.z * v.z);
        double speed = horiz + Math.abs(v.y) * 0.7;
        if (player.isGliding()) speed += 0.6;
        if (player.getAbilities() != null && player.getAbilities().flying) speed += 0.25;
        return (float) Math.min(1.0, speed * 4.0);
    }
}
