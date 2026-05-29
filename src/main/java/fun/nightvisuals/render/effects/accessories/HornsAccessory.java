package fun.nightvisuals.render.effects.accessories;

import net.minecraft.util.Identifier;

/**
 * Демонические рога — крупная витая воксельная модель, детальная с обеих сторон.
 *
 * <p>Каждый рог идёт по параметрической кривой: вырастает из костяного основания на голове,
 * уходит наружу-назад и закручивается вверх к ОСТРОМУ кончику. По телу идут кольца-наросты
 * (как годовые кольца), расположенные по спирали (двойной завиток), с подсветкой по гребню и
 * тёмными провалами между кольцами — объёмно и пиксельно. Кончик сужается в точку цепочкой
 * мельчающих вокселей. Лёгкое «дыхание»/покачивание и плавное появление при включении.</p>
 */
public class HornsAccessory extends Accessory {

    private static final Identifier TEX = Identifier.of("nightvisuals", "textures/accessories/horns.png");

    private static final int DARK   = 0xFF1E0505; // основание/провалы
    private static final int RED    = 0xFF8E1212; // тело
    private static final int RED_DK = 0xFF5C0C0C; // теневая сторона
    private static final int RED_HI = 0xFFBE2A2A; // гребень кольца
    private static final int RIDGE  = 0xFF731010; // кольцо
    private static final int TIP    = 0xFF2A0707; // кончик

    public HornsAccessory() {
        super("Рога", "Демонические витые рога", TEX, 44, 28);
    }

    @Override
    public void render(AccessoryContext ctx) {
        float s = ctx.scale;
        double bob = Math.sin(ctx.time * 1.5) * 0.005;
        double y = ctx.headY - 0.04 * s + bob * s;
        float yaw = -ctx.headYaw;            // следит за головой
        float sway = (float) Math.sin(ctx.time * 1.4) * 1.4f;
        float tilt = (float) Math.sin(ctx.time * 1.1 + 0.7) * 0.9f;

        float hp = Math.max(-45f, Math.min(45f, ctx.headPitch)) * 0.6f;
        Model3D.Batch b = Model3D.begin(ctx.matrices, ctx.camera, ctx.x, y, ctx.z, yaw, hp + sway, tilt);
        b.alpha(ctx.appear());
        float hs = s * 0.85f;                // чуть меньше
        horn(b, hs, 1f, ctx.time);
        horn(b, hs, -1f, ctx.time);
        b.draw();
    }

    private void horn(Model3D.Batch b, float s, float sgn, float time) {
        // костяное основание-розетка на голове
        b.box(sgn * 0.15f * s, 0f, -0.02f * s, 0.20f * s, 0.10f * s, 0.20f * s, DARK);
        b.box(sgn * 0.15f * s, 0.03f * s, -0.02f * s, 0.16f * s, 0.06f * s, 0.16f * s, RED_DK);

        int seg = 16;
        float twistTurns = 2.4f;     // число витков спирали наростов
        // запоминаем кончик кривой, чтобы продолжить острым шипом
        float lastX = 0f, lastY = 0f, lastZ = 0f, lastSize = 0f;

        for (int i = 0; i < seg; i++) {
            float t = i / (float) (seg - 1);

            // параметрическая кривая рога: наружу → назад → вверх (завивается)
            float x = (0.15f + (float) Math.sin(t * 1.05f) * 0.46f) * s;
            float y = (t * 0.92f + 0.06f * (float) Math.sin(t * Math.PI)) * s;
            float z = (-0.02f + t * t * 0.34f) * s;

            float size = (0.175f - t * 0.13f) * s;

            // основной воксель тела (с теневой левой стороной для объёма)
            int body = (i % 2 == 0) ? RED : RED_DK;
            if (i == 0) body = DARK;
            b.box(sgn * x, y, z, size, size * 1.05f, size, body);
            // детали тела (гребень/провал) — только вдали от кончика, чтобы остриё было чистым
            if (i > 0 && i < seg - 4) {
                // светлый гребень спереди-сверху — читается с обеих сторон
                b.box(sgn * x, y + size * 0.18f, z + size * 0.22f,
                        size * 0.62f, size * 0.30f, size * 0.5f, RED_HI);
                // тёмный провал снизу-сзади
                b.box(sgn * x, y - size * 0.22f, z - size * 0.22f,
                        size * 0.55f, size * 0.26f, size * 0.45f, DARK);
            }

            // кольцо-нарост по спирали (через сегмент)
            if (i % 2 == 1 && i < seg - 4) {
                float theta = t * twistTurns * (float) Math.PI * 2f;
                float px = (float) Math.cos(theta) * size * 0.5f;
                float pz = (float) Math.sin(theta) * size * 0.5f;
                // кольцо как утолщение + завитковый бугор на текущей стороне спирали
                b.box(sgn * x, y, z, size * 1.18f, size * 0.34f, size * 1.18f, RIDGE);
                b.box(sgn * (x + px), y, z + pz, size * 0.5f, size * 0.42f, size * 0.5f, RED_HI);
                // противоположный, меньший бугор — двойной завиток
                b.box(sgn * (x - px * 0.7f), y, z - pz * 0.7f, size * 0.34f, size * 0.32f, size * 0.34f, RED_DK);
            }

            lastX = x; lastY = y; lastZ = z; lastSize = size;
        }

        // ---- ОСТРЫЙ КОНЧИК: плавное сужение в точку вдоль касательной кривой ----
        // единичная касательная на конце кривой (вверх / чуть назад / чуть наружу)
        float dx = 0.234f, dy = 0.711f, dz = 0.662f;
        float cx = lastX, cy = lastY, cz = lastZ, ts = lastSize;
        for (int k = 0; k < 7; k++) {
            float step = ts * 0.95f;          // шаг ~ размеру вокселя → они перекрываются (без точек-разрывов)
            cx += dx * step;
            cy += dy * step;
            cz += dz * step;
            ts *= 0.74f;
            int col = (k < 2) ? RED : (k < 4 ? RED_DK : TIP);
            b.box(sgn * cx, cy, cz, ts, ts, ts, col);
        }
    }
}
