package fun.nightvisuals.render.effects.hitparticles;

public enum HitParticleShape {
    CIRCLE  ("Круг",      0,    1.35f,  0.55f,  0,    1.45f,  0.45f,  0.50f,  false),
    SQUARE  ("Квадрат",   1,    1.30f,  0.45f,  1,    1.40f,  0.40f,  0.40f,  false),
    HEART   ("Сердце",    2,    1.35f,  0.52f,  2,    1.45f,  0.48f,  0.48f,  false),
    STAR    ("Звезда",    3,    1.35f,  0.55f,  3,    1.45f,  0.50f,  0.50f,  false),
    DOLLAR  ("Доллар",    4,    1.30f,  0.42f,  4,    1.40f,  0.38f,  0.38f,  false),
    LIGHTNING("Молния",  5,    1.35f,  0.55f,  5,    1.45f,  0.50f,  0.50f,  false),
    CUBE    ("Куб",      6,    1.30f,  0.45f,  6,    1.40f,  0.40f,  0.40f,  false),
    DIAMOND ("Ромб",     7,    1.32f,  0.50f,  7,    1.36f,  0.48f,  0.44f,  false),
    SNOWFLAKE("Снежинка",8,    1.40f,  0.60f,  8,    1.46f,  0.58f,  0.46f,  false),
    SPIRAL  ("Спираль", 10,    1.34f,  0.50f, 10,    1.40f,  0.48f,  0.38f,  false),
    CROSS   ("Крест",   11,    1.30f,  0.48f, 11,    1.36f,  0.46f,  0.36f,  false);

    public final String  key;
    public final int     shaderId;
    public final float   shaderSizeMul;
    public final float   glow;
    public final int     auraId;
    public final float   auraSizeMul;
    public final float   auraGlow;
    public final float   auraAlpha;
    public final boolean sphereLighting;

    HitParticleShape(String key, int shaderId, float shaderSizeMul, float glow,
                     int auraId, float auraSizeMul, float auraGlow, float auraAlpha,
                     boolean sphereLighting) {
        this.key            = key;
        this.shaderId       = shaderId;
        this.shaderSizeMul  = shaderSizeMul;
        this.glow           = glow;
        this.auraId         = auraId;
        this.auraSizeMul    = auraSizeMul;
        this.auraGlow       = auraGlow;
        this.auraAlpha      = auraAlpha;
        this.sphereLighting = sphereLighting;
    }

    public static HitParticleShape fromKey(String key) {
        for (HitParticleShape s : values()) if (s.key.equals(key)) return s;
        return CIRCLE;
    }

    public boolean usesCenterGlow() {
        return this == HEART || this == STAR || this == LIGHTNING;
    }

    public float centerGlowSize(float size) {
        return switch (this) {
            case HEART     -> size * 1.05f;
            case STAR      -> size * 1.12f;
            case LIGHTNING -> size * 0.96f;
            default        -> size;
        };
    }
    public float centerCoreAlpha(float a) {
        return switch (this) {
            case HEART     -> a * 0.45f;
            case STAR      -> a * 0.52f;
            case LIGHTNING -> a * 0.42f;
            default        -> a * 0.40f;
        };
    }
    public float centerOuterAlpha(float a) {
        return switch (this) {
            case HEART     -> a * 0.12f;
            case STAR      -> a * 0.16f;
            case LIGHTNING -> a * 0.11f;
            default        -> a * 0.10f;
        };
    }
}
