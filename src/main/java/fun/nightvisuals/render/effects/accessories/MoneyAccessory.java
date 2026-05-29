package fun.nightvisuals.render.effects.accessories;

import net.minecraft.util.Identifier;

/**
 * Зелёные купюры: простые плоские банкноты, парят по орбите вокруг игрока
 * и слегка покачиваются. На каждой — рамка, портрет и знак $.
 */
public class MoneyAccessory extends Accessory {

    private static final Identifier TEX = Identifier.of("nightvisuals", "textures/accessories/money.png");
    private static final int GREEN = 0xFF3FA45C;
    private static final int GREEN_DK = 0xFF21663A;
    private static final int GREEN_LT = 0xFFAFE6C0;
    private static final int INK = 0xFFEAFBEF;

    private static final int BILLS = 3;

    public MoneyAccessory() {
        super("Купюры", "Зелёные купюры, парят вокруг", TEX, 32, 16);
    }

    @Override
    public void render(AccessoryContext ctx) {
        float s = ctx.scale * 0.85f;
        float op = ctx.appear();
        double cy = ctx.feetY + (ctx.headY - ctx.feetY) * 0.58;
        double radius = 0.62 * ctx.scale;

        for (int i = 0; i < BILLS; i++) {
            double ang = ctx.time * 0.6 + i * (Math.PI * 2.0 / BILLS);
            double x = ctx.x + Math.cos(ang) * radius;
            double z = ctx.z + Math.sin(ang) * radius;
            double y = cy + Math.sin(ctx.time * 1.5 + i) * 0.10 * ctx.scale;

            // купюра смотрит наружу по орбите + лёгкое покачивание
            float face = (float) (-Math.toDegrees(ang)) + 90f;
            float ry = face + (float) Math.sin(ctx.time * 1.2 + i) * 8f;
            float rp = (float) Math.sin(ctx.time * 1.0 + i * 1.3) * 6f;
            float rr = (float) Math.sin(ctx.time * 0.9 + i) * 5f;

            Model3D.Batch b = Model3D.begin(ctx.matrices, ctx.camera, x, y, z, ry, rp, rr);
            b.alpha(op);
            bill(b, s);
            b.draw();
        }
    }

    // Простая плоская купюра (пропорция как у банкноты ~2:1)
    private void bill(Model3D.Batch b, float s) {
        float W = 0.30f * s, H = 0.15f * s;
        float t = 0.02f * s;
        // тёмная рамка-подложка
        b.box(0f, 0f, 0f, W, H, t, GREEN_DK);
        // светло-зелёное поле
        b.box(0f, 0f, t * 0.4f, W * 0.88f, H * 0.78f, t * 0.6f, GREEN);
        // тонкая внутренняя рамка
        b.box(0f, 0f, t * 0.7f, W * 0.72f, H * 0.60f, t * 0.25f, GREEN_LT);
        b.box(0f, 0f, t * 0.85f, W * 0.66f, H * 0.50f, t * 0.2f, GREEN);
        // овал-портрет справа
        float px = W * 0.26f, pz = t * 0.95f;
        b.box(px, 0f, pz, H * 0.34f, H * 0.50f, t * 0.3f, GREEN_LT);
        b.box(px, 0f, pz + t * 0.2f, H * 0.22f, H * 0.34f, t * 0.2f, GREEN_DK);
        // знак $ слева
        float dx = -W * 0.24f;
        float bar = 0.018f * s;
        b.box(dx, 0f, pz, bar, H * 0.6f, t * 0.3f, INK);            // вертикаль
        b.box(dx, H * 0.22f, pz, H * 0.30f, bar, t * 0.3f, INK);    // верхний штрих
        b.box(dx, 0f, pz, H * 0.30f, bar, t * 0.3f, INK);          // средний штрих
        b.box(dx, -H * 0.22f, pz, H * 0.30f, bar, t * 0.3f, INK);   // нижний штрих
    }
}
