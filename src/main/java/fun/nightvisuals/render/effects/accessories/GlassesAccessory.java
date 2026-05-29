package fun.nightvisuals.render.effects.accessories;

import net.minecraft.util.Identifier;

/** Стильные очки-вайфареры: объёмная оправа + фиолетовые линзы с бликом, следят за головой. */
public class GlassesAccessory extends Accessory {

    private static final Identifier TEX = Identifier.of("nightvisuals", "textures/accessories/glasses.png");
    private static final int FRAME    = 0xFF17171C;   // оправа (тёмная)
    private static final int FRAME_HI = 0xFF2C2C36;   // блик оправы
    private static final int LENS_TOP = 0xEEB07CF6;   // линза светлая (верх)
    private static final int LENS_BOT = 0xEE6E37B0;   // линза тёмная (низ)
    private static final int LENS_GLO = 0x559D5BF0;   // мягкое свечение по краю
    private static final int SHINE    = 0xCCEFE4FF;   // диагональный блик

    public GlassesAccessory() {
        super("Очки", "Стильные очки", TEX, 48, 20);
    }

    @Override
    public void render(AccessoryContext ctx) {
        float s = ctx.scale;
        double y = ctx.headY - 0.20 * s;          // уровень глаз
        float yaw = -ctx.headYaw;                 // следит за головой
        float fz = 0.27f * s;                     // перед лицом

        Model3D.Batch b = Model3D.begin(ctx.matrices, ctx.camera, ctx.x, y, ctx.z, yaw, ctx.headPitch, 0f);
        b.alpha(ctx.appear());

        float lw = 0.115f * s;     // ширина линзы
        float lh = 0.085f * s;     // высота линзы
        float fr = 0.020f * s;     // толщина оправы
        float cxBase = 0.105f * s; // смещение центра линзы от центра лица

        // бровь-перекладина над обеими линзами (фирменная толстая планка)
        b.box(0f, lh + fr * 1.4f, fz, cxBase * 2f + lw + fr, fr * 1.6f, 0.05f * s, FRAME);
        b.box(0f, lh + fr * 1.4f, fz + 0.012f * s, cxBase * 2f + lw, fr * 0.8f, 0.02f * s, FRAME_HI);

        for (float sgn = -1f; sgn <= 1f; sgn += 2f) {
            float cx = sgn * cxBase;
            // лёгкий «wrap»: внешний край чуть назад
            float wrap = -0.02f * s;
            float ez = fz + (sgn != 0 ? 0f : 0f);

            // оправа вокруг линзы (4 стороны)
            b.box(cx, lh, ez, lw + fr, fr, 0.055f * s, FRAME);                       // верх
            b.box(cx, -lh, ez, lw + fr, fr, 0.055f * s, FRAME);                      // низ
            b.box(cx + sgn * (lw), 0f, ez + wrap, fr, lh * 2f + fr, 0.055f * s, FRAME); // внешний
            b.box(cx - sgn * (lw), 0f, ez, fr, lh * 2f + fr, 0.055f * s, FRAME);     // внутренний

            // мягкое свечение по контуру
            b.box(cx, 0f, ez - 0.004f * s, (lw + fr) * 1.06f, (lh + fr) * 2.0f, 0.012f * s, LENS_GLO);

            // линза — градиент (низ темнее, верх светлее)
            b.box(cx, -lh * 0.45f, ez + 0.004f * s, lw * 1.7f, lh * 0.95f, 0.018f * s, LENS_BOT);
            b.box(cx, lh * 0.45f, ez + 0.006f * s, lw * 1.7f, lh * 0.95f, 0.018f * s, LENS_TOP);

            // диагональный блик
            b.box(cx - sgn * lw * 0.45f, lh * 0.35f, ez + 0.014f * s, lw * 0.4f, lh * 0.32f, 0.01f * s, SHINE);
            b.box(cx - sgn * lw * 0.15f, -lh * 0.05f, ez + 0.014f * s, lw * 0.22f, lh * 0.2f, 0.01f * s, SHINE);

            // дужка вдоль виска назад к уху
            b.box(sgn * (cxBase + lw + fr), lh * 0.4f, fz - 0.20f * s, 0.03f * s, fr * 1.4f, 0.4f * s, FRAME);
            b.box(sgn * (cxBase + lw + fr), lh * 0.4f, fz + 0.005f * s, 0.03f * s, fr * 1.4f, 0.06f * s, FRAME_HI); // шарнир
        }
        // переносица
        b.box(0f, lh * 0.3f, fz, cxBase * 0.7f, fr * 1.3f, 0.05f * s, FRAME);
        b.draw();
    }
}
