package fun.nightvisuals.render.effects.predictions;

import net.minecraft.util.math.Vec3d;

public class PredictionsProjectileState {
    public long    birthTime;
    public long    lastSeenTime;
    public long    nextParticleSpawnTime;
    public long    lastGhostEmitTime;
    public long    ghostFadeStartTime = -1L;
    public Vec3d   lastParticlePos;
    public Vec3d   ghostLastHead;
    public GhostTrailData ghostTrail;

    public PredictionsProjectileState(long now) {
        this.birthTime             = now;
        this.lastSeenTime          = now;
        this.nextParticleSpawnTime = now;
        this.lastGhostEmitTime     = now;
    }

    public boolean isFading()  { return ghostFadeStartTime >= 0; }
    public void   startFade(long now) { if (!isFading()) ghostFadeStartTime = now; }
}
