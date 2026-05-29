 package fun.nightvisuals.render.effects.move;

public class MoveWaveState {
    public final double  x, y, z;
    public final float   yaw;
    public final boolean isLanding;
    public final long    startTime;

    public MoveWaveState(double x, double y, double z, float yaw, boolean isLanding) {
        this.x         = x;
        this.y         = y;
        this.z         = z;
        this.yaw       = yaw;
        this.isLanding = isLanding;
        this.startTime = System.currentTimeMillis();
    }
}