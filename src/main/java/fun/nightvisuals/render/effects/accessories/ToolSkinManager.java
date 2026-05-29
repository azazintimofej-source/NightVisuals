package fun.nightvisuals.render.effects.accessories;

/**
 * Управление косметическими скинами инструментов («драконья шкура»).
 *
 * <p>Один скин на все инструменты (меч/кирка/топор/лопата/арбалет), вид чуть отличается
 * по типу. При включении скин плавно «заливает» предмет за {@link #FILL_MS} — прогресс
 * считается от момента включения.</p>
 */
public final class ToolSkinManager {

    private ToolSkinManager() {}

    private static final long FILL_MS = 450L;
    private static boolean dragonSkin = false;
    private static long changedAtMs = 0L;

    public static boolean isDragonSkin() {
        return dragonSkin;
    }

    public static void setDragonSkin(boolean value) {
        if (value != dragonSkin) {
            dragonSkin = value;
            changedAtMs = System.currentTimeMillis();
        }
    }

    public static void toggleDragonSkin() {
        setDragonSkin(!dragonSkin);
    }

    /** 0..1 прогресс «заливки»: при включении растёт, при выключении убывает. */
    public static float fillProgress() {
        float p = (System.currentTimeMillis() - changedAtMs) / (float) FILL_MS;
        if (p < 0f) p = 0f;
        if (p > 1f) p = 1f;
        return dragonSkin ? p : (1f - p);
    }
}
