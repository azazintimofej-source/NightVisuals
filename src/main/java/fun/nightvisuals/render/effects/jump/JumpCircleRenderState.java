package fun.nightvisuals.render.effects.jump;

import net.minecraft.util.math.Vec3d;

public class JumpCircleRenderState {
    private final Vec3d pos;
    private final long startTime;

    public JumpCircleRenderState(Vec3d pos) {
        this.pos = pos;
        this.startTime = System.currentTimeMillis();
    }

    public Vec3d getPos() {
        return pos;
    }

    public long getStartTime() {
        return startTime;
    }
}
