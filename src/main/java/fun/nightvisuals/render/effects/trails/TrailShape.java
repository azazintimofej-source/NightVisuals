package fun.nightvisuals.render.effects.trails;

public enum TrailShape {
    CIRCLE   ("circle",    0, 0.98f, 0.22f,  0, 1.08f, 0.22f, 0.42f, false),
    SQUARE   ("square",    1, 0.92f, 0.14f,  1, 1.00f, 0.12f, 0.30f, false),
    HEART    ("heart",     2, 0.98f, 0.20f,  2, 1.05f, 0.18f, 0.38f, false),
    STAR     ("star",      3, 0.98f, 0.22f,  3, 1.08f, 0.22f, 0.42f, false),
    DOLLAR   ("dollar",    4, 0.94f, 0.10f,  4, 1.02f, 0.16f, 0.26f, false),
    LIGHTNING("lightning", 5, 0.96f, 0.24f,  5, 1.10f, 0.20f, 0.44f, false),
    CUBE     ("cube",      6, 0.92f, 0.14f,  6, 1.00f, 0.12f, 0.30f, false),
    DIAMOND  ("diamond",   7, 0.96f, 0.18f,  7, 1.04f, 0.18f, 0.32f, false),
    SNOWFLAKE("snowflake", 8, 1.02f, 0.24f,  8, 1.10f, 0.24f, 0.34f, false),
    FLAME    ("flame",     9, 1.00f, 0.26f,  9, 1.08f, 0.26f, 0.36f, false),
    SPIRAL   ("spiral",   10, 0.98f, 0.20f, 10, 1.06f, 0.20f, 0.30f, false),
    CROSS    ("cross",    11, 0.94f, 0.18f, 11, 1.02f, 0.16f, 0.28f, false),
    ;

    public final String  key;
    public final int     shaderShape;
    public final float   shaderSizeMultiplier;
    public final float   glow;
    public final int     auraShape;
    public final float   auraSizeMultiplier;
    public final float   auraGlow;
    public final float   auraAlpha;
    public final boolean legacy;

    TrailShape(String key, int shaderShape, float shaderSizeMul, float glow,
               int auraShape, float auraSizeMul, float auraGlow, float auraAlpha, boolean legacy) {
        this.key                  = key;
        this.shaderShape          = shaderShape;
        this.shaderSizeMultiplier = shaderSizeMul;
        this.glow                 = glow;
        this.auraShape            = auraShape;
        this.auraSizeMultiplier   = auraSizeMul;
        this.auraGlow             = auraGlow;
        this.auraAlpha            = auraAlpha;
        this.legacy               = legacy;
    }

    public static TrailShape fromKey(String key) {
        for (TrailShape s : values()) if (s.key.equals(key)) return s;
        return CIRCLE;
    }
}