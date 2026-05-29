package fun.nightvisuals.render.effects.accessories;

import net.minecraft.util.Identifier;

/** Колдовская шляпа: объёмный конус из кубов + поля + золотой ободок и звезда. */
public class HatAccessory extends Accessory {

    private static final Identifier TEX = Identifier.of("nightvisuals", "textures/accessories/hat.png");
    private static final int PURPLE = 0xFF6B3FB0;
    private static final int PURPLE_DK = 0xFF512E8A;
    private static final int GOLD = 0xFFE8B92E;
    private static final int GOLD_HI = 0xFFFFE98A;

    public HatAccessory() {
        super("Шляпа", "Колдовская шляпа со звездой", TEX, 40, 44);
    }

    @Override
    public void render(AccessoryContext ctx) {
        float s = ctx.scale;
        double bob = Math.sin(ctx.time * 1.3) * 0.01;
        double y = ctx.headY + (0.13 + bob) * s;          // чётко НА голове
        float yaw = -ctx.headYaw;            // следит за головой
        // наклон головы только частично — шляпа не «ныряет» в голову при взгляде вниз
        float hp = Math.max(-38f, Math.min(38f, ctx.headPitch)) * 0.45f;

        Model3D.Batch b = Model3D.begin(ctx.matrices, ctx.camera, ctx.x, y, ctx.z, yaw, hp, 0f);
        b.alpha(ctx.appear());

        // поля шляпы
        b.box(0f, 0f, 0f, 0.62f * s, 0.045f * s, 0.62f * s, PURPLE_DK);
        b.box(0f, 0.012f * s, 0f, 0.5f * s, 0.05f * s, 0.5f * s, PURPLE);
        // золотой ободок
        b.box(0f, 0.07f * s, 0f, 0.4f * s, 0.05f * s, 0.4f * s, GOLD);

        // конус: уменьшающиеся слои с лёгким наклоном вперёд
        int layers = 9;
        for (int i = 0; i < layers; i++) {
            float t = i / (float) (layers - 1);
            float ly = (0.12f + t * 0.46f) * s;
            float w = (0.34f - t * 0.3f) * s;
            float lean = (float) Math.sin(ctx.time * 1.0) * 0.01f + t * 0.05f;
            int col = (i % 2 == 0) ? PURPLE : PURPLE_DK;
            b.box(0f, ly, lean * s, Math.max(w, 0.05f * s), 0.08f * s, Math.max(w, 0.05f * s), col);
        }

        // звезда спереди (плюс из кубиков)
        float sy = 0.26f * s;
        float sz = 0.16f * s;
        float st = 0.05f * s;
        b.box(0f, sy, sz, st, st, st, GOLD_HI);
        b.box(st, sy, sz, st, st, st, GOLD_HI);
        b.box(-st, sy, sz, st, st, st, GOLD_HI);
        b.box(0f, sy + st, sz, st, st, st, GOLD_HI);
        b.box(0f, sy - st, sz, st, st, st, GOLD_HI);
        b.draw();
    }
}
