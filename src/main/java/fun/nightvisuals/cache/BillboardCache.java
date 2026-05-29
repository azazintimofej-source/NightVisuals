package fun.nightvisuals.cache;

import net.minecraft.client.MinecraftClient;
import org.joml.Quaternionf;

public final class BillboardCache {

    private static final float[] RIGHT = new float[3];
    private static final float[] UP = new float[3];
    private static long lastUpdateNs = 0;
    private static final long UPDATE_INTERVAL_NS = 1_000_000L;

    private BillboardCache() {}

    // Обновление
    public static void update() {
        long now = System.nanoTime();
        if ((now - lastUpdateNs) < UPDATE_INTERVAL_NS) return;
        lastUpdateNs = now;

        Quaternionf q = MinecraftClient.getInstance().getEntityRenderDispatcher().getRotation();
        float x = q.x(), y = q.y(), z = q.z(), w = q.w();
        RIGHT[0] = 1 - 2 * (y * y + z * z);
        RIGHT[1] = 2 * (x * y + w * z);
        RIGHT[2] = 2 * (x * z - w * y);
        UP[0] = 2 * (x * y - w * z);
        UP[1] = 1 - 2 * (x * x + z * z);
        UP[2] = 2 * (y * z + w * x);
    }

    // Право
    public static float[] right() { return RIGHT; }
    // Верх
    public static float[] up() { return UP; }
}