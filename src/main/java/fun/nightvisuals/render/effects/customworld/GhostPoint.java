package fun.nightvisuals.render.effects.customworld;

public class GhostPoint {
    public static final int TRAIL_LENGTH = 16;

    public enum State {
        ALIVE,
        FLEEING,
        DYING,
        RELOCATING
    }

    public double x, y, z;
    public double prevX, prevY, prevZ;
    public double velX, velY, velZ;
    public float timeOffset;

    public double smoothedX, smoothedY, smoothedZ;

    public final double[] trailX = new double[TRAIL_LENGTH];
    public final double[] trailY = new double[TRAIL_LENGTH];
    public final double[] trailZ = new double[TRAIL_LENGTH];
    public int trailIndex = 0;
    public boolean trailFilled = false;

    public State state = State.ALIVE;
    public long stateStartTime = 0;
    public float stateAlpha = 1f;

    public double targetX, targetY, targetZ;

    public double fleeVelX, fleeVelZ;

    public GhostPoint(double x, double y, double z, float timeOffset) {
        this.x = this.prevX = this.smoothedX = x;
        this.y = this.prevY = this.smoothedY = y;
        this.z = this.prevZ = this.smoothedZ = z;
        this.timeOffset = timeOffset;
        this.stateStartTime = System.currentTimeMillis();
        for (int i = 0; i < TRAIL_LENGTH; i++) {
            trailX[i] = x;
            trailY[i] = y;
            trailZ[i] = z;
        }
    }

    public void pushTrail() {
        trailX[trailIndex] = x;
        trailY[trailIndex] = y;
        trailZ[trailIndex] = z;
        trailIndex = (trailIndex + 1) % TRAIL_LENGTH;
        if (!trailFilled && trailIndex == 0) trailFilled = true;
    }

    public void updateSmoothedPosition() {
        smoothedX += (x - smoothedX) * 0.5;
        smoothedY += (y - smoothedY) * 0.5;
        smoothedZ += (z - smoothedZ) * 0.5;
    }

    public void setState(State newState) {
        this.state = newState;
        this.stateStartTime = System.currentTimeMillis();
    }

    public long getStateAge() {
        return System.currentTimeMillis() - stateStartTime;
    }
}
