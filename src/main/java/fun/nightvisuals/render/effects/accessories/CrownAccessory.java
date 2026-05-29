package fun.nightvisuals.render.effects.accessories;

import net.minecraft.util.Identifier;

/** Золотая корона: кольцо-обод из кубов + зубцы + самоцветы, объёмная, по корпусу. */
public class CrownAccessory extends Accessory {

    private static final Identifier TEX = Identifier.of("nightvisuals", "textures/accessories/crown.png");
    private static final int GOLD = 0xFFE8B92E;
    private static final int GOLD_HI = 0xFFFFE98A;
    private static final int RED = 0xFFE53935;
    private static final int BLUE = 0xFF3D6BFF;
    private static final int GREEN = 0xFF35D07F;

    public CrownAccessory() {
        super("Корона", "Золотая корона с самоцветами", TEX, 40, 28);
    }

    @Override
    public void render(AccessoryContext ctx) {
        float s = ctx.scale;
        double bob = Math.sin(ctx.time * 1.4) * 0.008;
        double y = ctx.headY + (0.12 + bob) * s;
        float yaw = -ctx.headYaw;            // следит за головой
        float hp = Math.max(-38f, Math.min(38f, ctx.headPitch)) * 0.4f;

        Model3D.Batch b = Model3D.begin(ctx.matrices, ctx.camera, ctx.x, y, ctx.z, yaw, hp, 0f);
        b.alpha(ctx.appear());
        int n = 20;
        float r = 0.185f * s;
        float band = 0.085f * s;
        float cube = 0.066f * s;
        int[] gems = {RED, GREEN, BLUE};
        for (int i = 0; i < n; i++) {
            double ang = Math.PI * 2 * i / n;
            float ox = (float) (Math.cos(ang) * r);
            float oz = (float) (Math.sin(ang) * r);
            // двойной обод (низ + верх) — толще и детальнее
            b.box(ox, -band * 0.5f, oz, cube, band * 0.7f, cube, GOLD);
            b.box(ox, 0.02f * s, oz, cube * 1.02f, band * 0.55f, cube * 1.02f, GOLD_HI);

            // зубцы: чередуются высокий-острый / низкий
            if (i % 2 == 0) {
                float spikeH = (i % 4 == 0) ? band * 2.4f : band * 1.3f;
                b.box(ox, band * 0.7f + spikeH * 0.3f, oz, cube * 0.82f, spikeH, cube * 0.82f, GOLD);
                // остриё
                b.box(ox, band * 0.7f + spikeH * 0.8f, oz, cube * 0.45f, spikeH * 0.5f, cube * 0.45f, GOLD_HI);
                // самоцвет на высоком зубце
                if (i % 4 == 0) {
                    b.box(ox, band * 0.7f + spikeH * 1.05f, oz, cube * 0.5f, cube * 0.5f, cube * 0.5f,
                            gems[(i / 4) % gems.length]);
                }
            }
        }
        // крупные самоцветы на ободе спереди
        b.box(0f, 0f, r, cube * 1.1f, band * 0.8f, cube * 0.6f, RED);
        b.box(r * 0.72f, 0f, r * 0.72f, cube * 0.95f, band * 0.75f, cube * 0.6f, GREEN);
        b.box(-r * 0.72f, 0f, r * 0.72f, cube * 0.95f, band * 0.75f, cube * 0.6f, BLUE);
        b.draw();
    }
}
