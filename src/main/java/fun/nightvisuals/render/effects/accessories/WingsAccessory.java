package fun.nightvisuals.render.effects.accessories;

import net.minecraft.util.Identifier;

/**
 * Пышные белые крылья ангела на спине — высокодетальная воксельная модель.
 *
 * <p>Силуэт собран как у настоящего птичьего крыла: костяк (плечо + предплечье + кисть),
 * затем четыре группы перьев, наложенных слоями спереди назад:
 * <ul>
 *   <li><b>кроющие</b> (coverts) — короткие перья у передней кромки, прикрывают основания;</li>
 *   <li><b>малые маховые</b> (secondaries) — средние перья вдоль предплечья;</li>
 *   <li><b>большие маховые</b> (primaries) — длинные перья на кисти, формируют «веер»;</li>
 *   <li><b>крылышко</b> (alula) — пара коротких перьев у сгиба.</li>
 * </ul>
 * Каждое перо — изогнутая цепочка вокселей с сужением к кончику, тремя слоями по толщине
 * (тень-зад / тело / светлый-перёд) и затемнённым кончиком, поэтому крыло детально с обеих
 * сторон и выглядит «нарисованным по пикселям».</p>
 *
 * <p>Анимация многосоставная: общий взмах (roll батча), подъём плеча, бегущая волна по
 * перьям с фазовым сдвигом, «дыхание» изгиба пера и трепет кончиков. В полёте/беге взмах
 * усиливается, при включении крыло плавно раскрывается.</p>
 */
public class WingsAccessory extends Accessory {

    private static final Identifier TEX = Identifier.of("nightvisuals", "textures/accessories/wings.png");

    // палитра белого оперения (тёплый ангельский белый с холодными тенями)
    private static final int HILITE  = 0xFFFFFFFF;
    private static final int WHITE    = 0xFFF6F8FD;
    private static final int WHITE_MID = 0xFFDEE3F1;
    private static final int WHITE_DK = 0xFFC2C9DD;
    private static final int SHADE    = 0xFFA9B1C9;
    private static final int SHADOW   = 0xFF8E97B6;
    private static final int BONE     = 0xFFE7EAF3;
    private static final int GOLD     = 0xFFF2D98C; // лёгкий золотой акцент у сгиба

    public WingsAccessory() {
        super("Крылья", "Пышные белые крылья ангела", TEX, 80, 48);
    }

    @Override
    public void render(AccessoryContext ctx) {
        float open = ctx.appear();          // 0..1 раскрытие при включении
        float m = ctx.motion();             // 0..1 активность движения/полёта

        // === АНИМАЦИЯ (многосоставная) ===
        // базовый «дышащий» взмах в покое + сильный взмах в полёте
        float idleSpeed = 1.7f;
        float flySpeed  = 2.4f + 5.2f * m;
        float idleAmp   = 4.5f;
        float flyAmp    = 9f + 30f * m;
        float idle = (float) Math.sin(ctx.time * idleSpeed) * idleAmp;
        float fly  = (float) Math.sin(ctx.time * flySpeed) * flyAmp;
        float flap = idle + fly + 7f * m;                 // вверх-смещение в полёте
        // подъём/опускание плеча в противофазе кончику — крыло «гребёт»
        float shoulderLift = (float) Math.sin(ctx.time * flySpeed - 0.6) * (1.2f + 4f * m);
        float pitch = 8f + shoulderLift;
        // лёгкий разворот раскрытия
        float spread = (1f - open) * 78f;

        wing(ctx, 1f, flap + spread, pitch, open, m);
        wing(ctx, -1f, flap + spread, pitch, open, m);
    }

    private void wing(AccessoryContext ctx, float sgn, float flap, float pitch, float open, float m) {
        float full = ctx.scale;
        float s = full * 0.52f;                   // нормальный (не гигантский) размер крыла
        double baseY = ctx.headY - 0.46 * full;   // верх спины (между лопаток)
        float yaw = -ctx.bodyYaw;
        float bz = -0.16f * full;                 // на спине, позади корпуса

        Model3D.Batch b = Model3D.begin(ctx.matrices, ctx.camera, ctx.x, baseY, ctx.z,
                yaw, pitch, sgn * flap);
        b.alpha(open);

        // ---- КОСТЯК КРЫЛА ----
        // плечо (humerus) — толстый блок у тела
        b.box(sgn * 0.11f * s, 0.06f * s, bz, 0.22f * s, 0.34f * s, 0.20f * s, WHITE);
        b.box(sgn * 0.11f * s, 0.06f * s, bz + 0.10f * s, 0.20f * s, 0.30f * s, 0.04f * s, HILITE);
        b.box(sgn * 0.11f * s, 0.06f * s, bz - 0.10f * s, 0.20f * s, 0.30f * s, 0.04f * s, SHADE);
        // золотой акцент-кольцо у плеча
        b.box(sgn * 0.17f * s, -0.06f * s, bz, 0.07f * s, 0.07f * s, 0.16f * s, GOLD);

        float reach = 0.16f + open * 0.86f;       // размах растёт при раскрытии
        // предплечье/кисть — несущая кость вдоль передней кромки (дуга)
        int boneN = 10;
        float[] edgeX = new float[boneN];
        float[] edgeY = new float[boneN];
        for (int i = 0; i < boneN; i++) {
            float u = i / (float) (boneN - 1);
            float ex = (0.18f + u * reach) * s;
            // ведущая кромка поднимается и слегка опускается у кончика — округлый верх
            float ey = (0.05f + (float) Math.sin(u * 1.55f) * 0.52f - u * 0.06f) * s;
            edgeX[i] = ex;
            edgeY[i] = ey;
            float bw = (0.105f - u * 0.05f) * s;
            b.box(sgn * ex, ey, bz, bw, 0.10f * s, 0.15f * s, BONE);
            // сустав-утолщение
            if (i == (int) (boneN * 0.45f)) {
                b.box(sgn * ex, ey, bz, bw * 1.4f, 0.14f * s, 0.17f * s, WHITE_MID);
            }
        }

        // ---- ПЕРЬЯ ----
        // вспомогательная функция эджа: интерполяция по дуге кромки
        // три группы: coverts (короткие), secondaries (средние), primaries (длинные)

        int N = 18;                                // всего «слотов» перьев вдоль кромки
        for (int c = 0; c < N; c++) {
            float u = c / (float) (N - 1);
            // позиция корня пера на дуге кромки
            float lx = lerpEdgeX(edgeX, u);
            float ly = lerpEdgeY(edgeY, u);

            // профиль длины: округлый «веер» — максимум ближе к кисти (u~0.62)
            float prof = (float) Math.sin(Math.min(1f, u * 0.5f + 0.28f) * Math.PI);
            float primLen = (0.20f + 0.66f * prof) * s;

            // бегущая волна с фазовым сдвигом по индексу пера
            float wave = (float) Math.sin(ctx.time * (3.0 + 4.5 * m) + c * 0.55);
            float droop = wave * (0.03f + 0.05f * m) * s;          // трепет кончика
            float curl = (0.06f + 0.05f * open) * s + wave * 0.028f * s * (0.5f + m);
            float lean = 0.10f + 0.05f * (float) Math.sin(ctx.time * 1.3 + c * 0.4);

            // основное большое маховое перо
            int colBase = (c % 2 == 0) ? WHITE : WHITE_MID;
            int colTip  = (c % 2 == 0) ? WHITE_MID : WHITE_DK;
            feather(b, s, sgn, lx, ly, bz, primLen, 0.15f * s, colBase, colTip, curl, lean, droop, true);

            // кроющее перо (короткое) поверх основания, чуть выше и ближе к зрителю
            float covLen = (0.10f + 0.16f * prof) * s;
            feather(b, s, sgn, lx, ly + 0.03f * s, bz + 0.06f * s, covLen, 0.12f * s,
                    HILITE, WHITE_MID, curl * 0.5f, lean * 0.6f, droop * 0.5f, false);

            // кроющее перо СЗАДИ — закрывает изнанку, «зад» крыла тоже проработан
            feather(b, s, sgn, lx, ly + 0.02f * s, bz - 0.10f * s, covLen * 0.94f, 0.11f * s,
                    WHITE_DK, SHADE, curl * 0.5f, lean * 0.6f, droop * 0.5f, false);
        }

        // ---- КРЫЛЫШКО (alula) у сгиба ----
        float ax = lerpEdgeX(edgeX, 0.32f);
        float ay = lerpEdgeY(edgeY, 0.32f);
        for (int k = 0; k < 3; k++) {
            float kk = k / 2f;
            float al = (0.16f - kk * 0.04f) * s;
            feather(b, s, sgn, ax + sgn * kk * 0.05f * s, ay + 0.07f * s, bz + 0.09f * s,
                    al, 0.085f * s, WHITE, WHITE_DK, 0.04f * s, 0.06f, 0f, false);
        }

        b.draw();
    }

    /** Линейная интерполяция X-кромки по нормали u (0..1). */
    private float lerpEdgeX(float[] arr, float u) {
        float f = u * (arr.length - 1);
        int i = (int) f;
        if (i >= arr.length - 1) return arr[arr.length - 1];
        return arr[i] + (arr[i + 1] - arr[i]) * (f - i);
    }

    private float lerpEdgeY(float[] arr, float u) {
        float f = u * (arr.length - 1);
        int i = (int) f;
        if (i >= arr.length - 1) return arr[arr.length - 1];
        return arr[i] + (arr[i + 1] - arr[i]) * (f - i);
    }

    /**
     * Одно перо как изогнутая цепочка вокселей: спускается вниз от кромки, изгибается
     * в глубину (curl) и слегка наружу (lean), сужается к кончику, три слоя по толщине.
     */
    private void feather(Model3D.Batch b, float s, float sgn, float rx, float ry, float bz,
                         float length, float width, int colBase, int colTip,
                         float curl, float lean, float droop, boolean darkTip) {
        int M = 6;
        for (int j = 0; j < M; j++) {
            float v = j / (float) (M - 1);
            float seg = length / M;
            float fy = ry - v * length - droop * v;
            float fx = rx + sgn * lean * v * length;
            float fz = bz - (float) Math.sin(v * Math.PI) * curl;     // дуга назад (за спину)
            float w = width * (1f - v * 0.55f);
            float segH = seg * 1.35f;

            // три слоя по толщине: тень-зад / тело / светлый-перёд
            for (int d = -1; d <= 1; d++) {
                float dz = fz + d * 0.05f * s;
                int col;
                if (d == -1) col = (j % 2 == 0) ? WHITE_DK : SHADE;  // задний слой двухтонный — детально сзади
                else if (d == 1) col = (j == 0) ? HILITE : colBase;
                else col = colBase;
                b.box(sgn * fx, fy, dz, w, segH, 0.05f * s, col);
            }
            // центральный стержень-рахис: читается с обеих сторон (перо смотрится «нарисованным»)
            b.box(sgn * fx, fy, fz + 0.075f * s, 0.022f * s, segH, 0.035f * s, BONE);     // перёд
            b.box(sgn * fx, fy, fz - 0.075f * s, 0.022f * s, segH, 0.035f * s, SHADOW);   // зад
            // боковая «бородка» пера для пышности
            if (j > 0 && j < M - 1) {
                b.box(sgn * (fx + width * 0.45f), fy, fz, 0.04f * s, segH * 0.8f, 0.045f * s, WHITE_MID);
                b.box(sgn * (fx - width * 0.45f), fy, fz, 0.04f * s, segH * 0.8f, 0.045f * s, SHADE);
            }
            // затемнённый кончик
            if (darkTip && j >= M - 2) {
                b.box(sgn * fx, fy, fz, w * 0.95f, segH * 0.9f, 0.06f * s, colTip);
            }
        }
    }
}
