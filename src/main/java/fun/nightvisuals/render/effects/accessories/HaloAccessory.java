package fun.nightvisuals.render.effects.accessories;

import net.minecraft.util.Identifier;

import fun.nightvisuals.render.color.ColorUtils;

/** Золотой нимб: гладкое светящееся кольцо над головой с бегущим бликом, парит и вращается. */
public class HaloAccessory extends Accessory {

    private static final Identifier TEX = Identifier.of("nightvisuals", "textures/accessories/halo.png");
    private static final int GOLD    = 0xFFD9A11F;   // основной металл
    private static final int GOLD_DK = 0xFF9A6E11;   // тень кольца
    private static final int GOLD_HI = 0xFFFFE9A0;   // светлый металл
    private static final int SHEEN   = 0xFFFFFBE0;   // бегущий блик
    private static final int GLOW    = 0x44FFD86B;   // мягкое свечение

    public HaloAccessory() {
        super("Нимб", "Золотое кольцо над головой", TEX, 64, 32);
    }

    @Override
    public void render(AccessoryContext ctx) {
        float s = ctx.scale;
        double bob = Math.sin(ctx.time * 1.6) * 0.022;
        double y = ctx.headY + (0.40 + bob) * s;
        float spin = (ctx.time * 35f) % 360f;
        float tiltWob = 10f + (float) Math.sin(ctx.time * 0.9) * 4f;   // живой наклон

        Model3D.Batch b = Model3D.begin(ctx.matrices, ctx.camera, ctx.x, y, ctx.z, spin, tiltWob, 0f);
        b.alpha(ctx.appear());

        int n = 40;
        float r = 0.32f * s;
        float cw = 0.072f * s;     // ширина сечения кольца
        float ch = 0.05f * s;      // высота сечения
        float sheenPos = (ctx.time * 1.6f) % 1f;   // бегущий блик 0..1

        for (int i = 0; i < n; i++) {
            double ang = Math.PI * 2 * i / n;
            float ox = (float) (Math.cos(ang) * r);
            float oz = (float) (Math.sin(ang) * r);

            // насколько близок сегмент к бегущему блику (0..1)
            float fpos = i / (float) n;
            float d = Math.abs(fpos - sheenPos);
            d = Math.min(d, 1f - d);
            float sheen = Math.max(0f, 1f - d * 6f);

            int base = ColorUtils.lerp(GOLD, GOLD_HI, sheen);
            int top  = ColorUtils.lerp(GOLD_HI, SHEEN, sheen);

            // сечение кольца из 3 слоёв → округлый объём
            b.box(ox, -ch * 0.4f, oz, cw, ch * 0.55f, cw, GOLD_DK);          // низ-тень
            b.box(ox, 0f, oz, cw * 1.02f, ch * 0.6f, cw * 1.02f, base);      // тело
            b.box(ox, ch * 0.4f, oz, cw * 0.7f, ch * 0.45f, cw * 0.7f, top); // верхний гребень-блик
        }

        // мягкое свечение-ореол под кольцом (плоский полупрозрачный диск из кубиков)
        b.alpha(ctx.appear() * 0.6f);
        int ng = 20;
        float rg = r * 1.12f;
        for (int i = 0; i < ng; i++) {
            double ang = Math.PI * 2 * i / ng;
            float ox = (float) (Math.cos(ang) * rg);
            float oz = (float) (Math.sin(ang) * rg);
            b.box(ox, -ch * 0.2f, oz, cw * 1.5f, ch * 0.2f, cw * 1.5f, GLOW);
        }
        b.draw();
    }
}
