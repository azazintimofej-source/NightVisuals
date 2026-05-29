package fun.nightvisuals.hud;

import net.minecraft.client.MinecraftClient;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class HudLayoutManager {
    private static final Map<HudElement, float[]> REL_POS = new WeakHashMap<>();
    private static int lastW = -1;
    private static int lastH = -1;
    private static final int MARGIN = 6;

    public static void updateForScreenChange(List<HudElement> elements) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.getWindow() == null) return;

        int w = mc.getWindow().getScaledWidth();
        int h = mc.getWindow().getScaledHeight();
        if (w <= 0 || h <= 0) return;

        boolean sizeChanged = (lastW != w || lastH != h);
        lastW = w;
        lastH = h;

        for (HudElement e : elements) {
            int ew = e.getWidth();
            int eh = e.getHeight();

            if (ew <= 0 || eh <= 0) continue;

            float[] rel = REL_POS.computeIfAbsent(e, k -> new float[]{-1f, -1f});

            if (rel[0] < 0f || rel[1] < 0f) {
                rel[0] = Math.max(0f, Math.min(1f, (float) e.getX() / w));
                rel[1] = Math.max(0f, Math.min(1f, (float) e.getY() / h));
            }

            if (sizeChanged) {
                int newX = Math.round(rel[0] * w);
                int newY = Math.round(rel[1] * h);

                int maxX = Math.max(MARGIN, w - ew - MARGIN);
                int maxY = Math.max(MARGIN, h - eh - MARGIN);

                e.setX(Math.max(MARGIN, Math.min(newX, maxX)));
                e.setY(Math.max(MARGIN, Math.min(newY, maxY)));
            }
        }
    }

    public static void syncDraggedPosition(HudElement e) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.getWindow() == null) return;

        int w = mc.getWindow().getScaledWidth();
        int h = mc.getWindow().getScaledHeight();
        if (w <= 0 || h <= 0 || e.getWidth() <= 0 || e.getHeight() <= 0) return;

        float[] rel = REL_POS.computeIfAbsent(e, k -> new float[]{-1f, -1f});
        rel[0] = Math.max(0f, Math.min(1f, (float) e.getX() / w));
        rel[1] = Math.max(0f, Math.min(1f, (float) e.getY() / h));
    }
}