package fun.nightvisuals.gui.utils;

import fun.nightvisuals.render.Render;
import fun.nightvisuals.render.color.ColorUtils;
import net.minecraft.client.util.math.MatrixStack;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public final class NVRainRenderer {
    private NVRainRenderer() {}
    private static final List<Drop> drops = new ArrayList<>();
    private static final Random rng = new Random();
    private static final int MAX = 90;
    private static final float SMIN = 280f, SMAX = 520f;
    private static final float LMIN = 18f, LMAX = 45f;
    private static final float THICK = 0.8f, WIND = 0.08f;
    private static final int COL = 0xFF888888;
    private static final float AMIN = 0.03f, AMAX = 0.09f;

    public static void render(MatrixStack m, int w, int h, float d, float intensity) {
        float dt = Math.min(d, 0.05f);
        int target = (int)(MAX * Math.max(0f, Math.min(1f, intensity)));
        while (drops.size() < target) drops.add(spawn(w, h));
        Iterator<Drop> it = drops.iterator();
        while (it.hasNext()) {
            Drop dr = it.next();
            dr.y += dr.speed * dt; dr.x += (float)Math.tan(WIND) * dr.speed * dt;
            if (dr.y > h + 30) { it.remove(); continue; }
            float tx = dr.x - (float)Math.sin(WIND) * dr.len, ty = dr.y - dr.len;
            Render.gradientLine(m, tx, ty, dr.x, dr.y, THICK,
                    ColorUtils.withAlpha(COL, dr.alpha * 0.15f), ColorUtils.withAlpha(COL, dr.alpha));
        }
    }
    public static void reset() { drops.clear(); }
    private static Drop spawn(int w, int h) {
        Drop d = new Drop();
        d.x = rng.nextFloat()*(w+60)-30; d.y = -rng.nextFloat()*h*0.4f-30;
        d.speed = SMIN+rng.nextFloat()*(SMAX-SMIN); d.len = LMIN+rng.nextFloat()*(LMAX-LMIN);
        d.alpha = AMIN+rng.nextFloat()*(AMAX-AMIN); return d;
    }
    private static class Drop { float x,y,speed,len,alpha; }
}
