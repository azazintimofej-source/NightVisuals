package fun.nightvisuals.render.effects;

import java.awt.Color;

public class KillEffectInstance {
    public final double x, y, z;
    public final float entityHeight;
    public final long startTime;
    public final long durationMs;
    public final String mode;
    public final Color c1, c2;
    public final int ghostCount;
    public final float size;
    public final float ghostSizeVal;
    public final float ghostRangeVal;
    public final int entityId;

    public KillEffectInstance(double x, double y, double z, float entityHeight,
                              long startTime, long durationMs, String mode,
                              Color c1, Color c2, int ghostCount,
                              float size, float ghostSizeVal, float ghostRangeVal,
                              int entityId) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.entityHeight = entityHeight;
        this.startTime = startTime;
        this.durationMs = durationMs;
        this.mode = mode;
        this.c1 = c1;
        this.c2 = c2;
        this.ghostCount = ghostCount;
        this.size = size;
        this.ghostSizeVal = ghostSizeVal;
        this.ghostRangeVal = ghostRangeVal;
        this.entityId = entityId;
    }

    public float getProgress() {
        long elapsed = System.currentTimeMillis() - startTime;
        return Math.min(1f, Math.max(0f, (float) elapsed / (float) durationMs));
    }

    public boolean isExpired() {
        return System.currentTimeMillis() - startTime > durationMs;
    }
}