package fun.nightvisuals.render.effects.trails;

import net.minecraft.util.math.Vec3d;

public final class TrailPoint {
    public final Vec3d pos;
    public final long  time;

    public TrailPoint(Vec3d pos, long time) {
        this.pos  = pos;
        this.time = time;
    }
}