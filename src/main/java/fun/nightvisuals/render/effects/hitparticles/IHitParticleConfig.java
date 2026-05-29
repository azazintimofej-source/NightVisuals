package fun.nightvisuals.render.effects.hitparticles;

import java.awt.Color;

/**
 * Common interface for modules that drive the HitParticle system.
 * Implemented by both HitParticles and CustomWorld.
 */
public interface IHitParticleConfig {
    int    getLifeTime();
    float  getGravity();
    float  getSize();
    float  getSpeed();
    float  getFallSpeed();
    float  getSpread();
    int    getAmount();
    String getMoveMode();
    boolean isGradient();
    Color  getColorStart();
    Color  getColorEnd();
    Color  getSingleColor();
    String getShape();
}
