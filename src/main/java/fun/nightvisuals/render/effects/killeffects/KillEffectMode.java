package fun.nightvisuals.render.effects.killeffects;

import java.util.Locale;

public final class KillEffectMode {
    private KillEffectMode() {}

    public static final String GHOST_BURST = "ghostburst";
    public static final String BEAM        = "beam";
    public static final String SOUL        = "soul";
    public static final String LIGHTNING   = "lightning";
    public static final String SHATTER     = "shatter";
    public static final String HEAD_BURST  = "headburst";
    public static final String DISSOLVE    = "dissolve";
    public static final String BURST = "burst";

    public static String toKey(String displayName) {
        if (displayName == null) return "";
        return switch (displayName) {
            case "Призрачный взрыв" -> GHOST_BURST;
            case "Луч"              -> BEAM;
            case "Душа"             -> SOUL;
            case "Молния"           -> LIGHTNING;
            case "Осколки"          -> SHATTER;
            case "Взрыв головы"     -> HEAD_BURST;
            case "Растворение"      -> DISSOLVE;
            default                 -> displayName.toLowerCase(Locale.ROOT);
        };
    }

    public static String toDissolveKey(String displayName) {
        if (displayName == null) return GHOST_BURST;
        return switch (displayName) {
            case "Призрачный взрыв" -> BURST;
            case "Душа"             -> SOUL;
            case "Осколки"          -> SHATTER;
            case "Молния"           -> LIGHTNING;
            case "Взрыв головы"     -> HEAD_BURST;
            case "Растворение"      -> DISSOLVE;
            case "Луч"              -> BEAM;
            default                 -> displayName.toLowerCase(Locale.ROOT);
        };
    }

    public static long dissolveDurationMs(String displayName, long baseMs) {
        return switch (displayName) {
            case "Призрачный взрыв" -> (long)(baseMs * 0.25f);
            case "Осколки"          -> (long)(baseMs * 0.40f);
            case "Молния"           -> (long)(baseMs * 0.50f);
            case "Взрыв головы"     -> (long)(baseMs * 0.30f);
            default                 -> baseMs;
        };
    }
}