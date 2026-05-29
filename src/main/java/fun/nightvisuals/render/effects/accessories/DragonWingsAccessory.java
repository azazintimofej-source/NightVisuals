package fun.nightvisuals.render.effects.accessories;

import net.minecraft.util.Identifier;

/**
 * Драконьи крылья на спине — тёмно-красная анатомическая воксельная модель.
 *
 * <p>Скелет как у настоящего крыла-перепонки: плечевой сустав → плечевая кость → локоть →
 * предплечье → запястье, из которого веером расходятся четыре пальца-фаланги, каждый с
 * костяным когтем на кончике, плюс большой палец-коготь у сгиба. Между пальцами натянута
 * кожистая перепонка, собранная из чешуйчатых панелей с прожилками-венами, бликами чешуи и
 * провисанием (катенария) между пальцами.</p>
 *
 * <p>Анимация: общий взмах (roll), подъём плеча, «разведение» пальцев (перепонка дышит),
 * бегущая рябь по перепонке с фазовым сдвигом по пальцу и ряду, дрожь когтей. В полёте взмах
 * усиливается, при включении крыло раскрывается из сложенного.</p>
 */
public class DragonWingsAccessory extends Accessory {

    private static final Identifier TEX = Identifier.of("nightvisuals", "textures/accessories/dragon_wings.png");

    // палитра: тёмно-красная кожа + почти чёрные кости + костяные когти
    private static final int MEM      = 0xFF6E1414;
    private static final int MEM_DK   = 0xFF4A0E0E;
    private static final int MEM_HI   = 0xFF8E1E1E;
    private static final int MEM_VEIN = 0xFF34090A;
    private static final int MEM_SCALE = 0xFF9A2626;
    private static final int BONE     = 0xFF2A0808;
    private static final int BONE_HI  = 0xFF441111;
    private static final int CLAW     = 0xFFE8DCC0;
    private static final int CLAW_DK  = 0xFF9A8C68;

    public DragonWingsAccessory() {
        super("Драконьи крылья", "Тёмно-красные чешуйчатые крылья", TEX, 64, 48);
    }

    @Override
    public void render(AccessoryContext ctx) {
        float open = ctx.appear();
        float m = ctx.motion();

        float idleSpeed = 1.4f;
        float flySpeed  = 2.0f + 4.4f * m;
        float idle = (float) Math.sin(ctx.time * idleSpeed) * 5f;
        float fly  = (float) Math.sin(ctx.time * flySpeed) * (10f + 28f * m);
        float flap = idle + fly + 6f * m;
        float lift = (float) Math.sin(ctx.time * flySpeed - 0.5) * (2f + 5f * m);
        float pitch = 10f + lift;
        float fold = (1f - open) * 64f;

        wing(ctx, 1f, flap + fold, pitch, open, m);
        wing(ctx, -1f, flap + fold, pitch, open, m);
    }

    private void wing(AccessoryContext ctx, float sgn, float flap, float pitch, float open, float m) {
        float full = ctx.scale;
        float s = full * 0.60f;                   // нормальный размер, чуть больше ангельских
        double baseY = ctx.headY - 0.46 * full;
        float yaw = -ctx.bodyYaw;
        float bz = -0.18f * full;
        float fly = 2.0f + 4.4f * m;

        Model3D.Batch b = Model3D.begin(ctx.matrices, ctx.camera, ctx.x, baseY, ctx.z,
                yaw, pitch, sgn * flap);
        b.alpha(open);

        float reach = 0.28f + open * 0.42f;

        // ---- КОСТЯК ----
        // плечевой сустав
        b.box(sgn * 0.10f * s, 0.04f * s, bz, 0.22f * s, 0.30f * s, 0.20f * s, BONE);
        b.box(sgn * 0.10f * s, 0.10f * s, bz + 0.09f * s, 0.16f * s, 0.16f * s, 0.05f * s, BONE_HI);

        // плечевая кость до локтя
        float ex = (0.16f + 0.36f * reach) * s;   // локоть
        float ey = (0.20f + 0.10f * open) * s;
        drawBone(b, s, sgn, 0.14f * s, 0.06f * s, ex, ey, bz, 0.10f * s, BONE, BONE_HI);

        // предплечье до запястья
        float wx = (0.18f + 0.92f * reach) * s;   // запястье
        float wy = (0.30f + 0.06f * open) * s;
        drawBone(b, s, sgn, ex, ey, wx, wy, bz, 0.09f * s, BONE, BONE_HI);
        // локтевой шип
        b.box(sgn * ex, ey + 0.07f * s, bz, 0.06f * s, 0.12f * s, 0.07f * s, CLAW_DK);

        // большой палец-коготь у запястья (вверх-вперёд)
        b.box(sgn * (wx - 0.02f * s), wy + 0.10f * s, bz + 0.05f * s, 0.05f * s, 0.16f * s, 0.05f * s, BONE);
        claw(b, s, sgn, wx - 0.02f * s, wy + 0.20f * s, bz + 0.05f * s, 1f);

        // ---- ПАЛЬЦЫ (фаланги) веером из запястья ----
        int F = 4;
        float[] tipX = new float[F];
        float[] tipY = new float[F];
        // углы пальцев: верхний почти горизонтально наружу, нижние вниз
        float[] baseDeg = {18f, -14f, -42f, -70f};
        float[] lenK   = {1.02f, 0.96f, 0.82f, 0.62f};
        for (int f = 0; f < F; f++) {
            float spread = (float) Math.sin(ctx.time * fly + f * 0.7) * (2.5f + 6f * m);
            float deg = baseDeg[f] + spread + (1f - open) * (-30f); // сложены — прижаты вниз
            float rad = (float) Math.toRadians(deg);
            float len = lenK[f] * (0.42f + 0.34f * reach) * s;
            float fx = wx + (float) Math.cos(rad) * len;
            float fy = wy + (float) Math.sin(rad) * len;
            tipX[f] = fx;
            tipY[f] = fy;
            // костяной палец из сегментов (сужается)
            drawBoneTapered(b, s, sgn, wx, wy, fx, fy, bz, 0.075f * s, 0.035f * s, BONE, BONE_HI);
            // коготь на кончике
            float clawDeg = deg;
            float cdx = (float) Math.cos(Math.toRadians(clawDeg)) * 0.10f * s;
            float cdy = (float) Math.sin(Math.toRadians(clawDeg)) * 0.10f * s;
            claw(b, s, sgn, fx + cdx, fy + cdy, bz, 1f);
        }

        // ---- ПЕРЕПОНКА ----
        // ведущая панель: от плеча/локтя до первого пальца
        membrane(b, s, sgn, ex, ey, wx, wy, tipX[0], tipY[0], bz, ctx.time, 0, open, m);
        // панели между соседними пальцами
        for (int f = 0; f < F - 1; f++) {
            membrane(b, s, sgn, wx, wy, tipX[f], tipY[f], tipX[f + 1], tipY[f + 1], bz,
                    ctx.time, f + 1, open, m);
        }
        // нижняя «хвостовая» панель от последнего пальца к телу
        membrane(b, s, sgn, wx, wy, tipX[F - 1], tipY[F - 1], 0.10f * s, -0.20f * s, bz,
                ctx.time, F, open, m);

        b.draw();
    }

    /** Костяной коготь: сужающаяся цепочка светлых вокселей с тёмным основанием. */
    private void claw(Model3D.Batch b, float s, float sgn, float x, float y, float z, float scale) {
        float cs = 0.07f * s * scale;
        b.box(sgn * x, y, z, cs, cs, cs, CLAW_DK);
        for (int k = 0; k < 3; k++) {
            cs *= 0.7f;
            y += 0.045f * s * scale;
            x += sgn * 0.02f * s * scale;
            b.box(sgn * x, y, z, cs, cs * 1.3f, cs, CLAW);
        }
    }

    /** Прямая кость постоянной толщины из цепочки вокселей. */
    private void drawBone(Model3D.Batch b, float s, float sgn, float x0, float y0,
                          float x1, float y1, float bz, float thick, int col, int hi) {
        int n = 5;
        for (int i = 0; i <= n; i++) {
            float t = i / (float) n;
            float x = x0 + (x1 - x0) * t;
            float y = y0 + (y1 - y0) * t;
            b.box(sgn * x, y, bz, thick, thick, 0.13f * s, col);
            b.box(sgn * x, y, bz + 0.07f * s, thick * 0.7f, thick * 0.7f, 0.03f * s, hi);
        }
    }

    /** Сужающаяся кость (палец): толщина падает от base к tip. */
    private void drawBoneTapered(Model3D.Batch b, float s, float sgn, float x0, float y0,
                                 float x1, float y1, float bz, float t0, float t1, int col, int hi) {
        int n = 6;
        for (int i = 0; i <= n; i++) {
            float t = i / (float) n;
            float x = x0 + (x1 - x0) * t;
            float y = y0 + (y1 - y0) * t;
            float th = t0 + (t1 - t0) * t;
            b.box(sgn * x, y, bz, th, th, 0.12f * s, col);
            b.box(sgn * x, y, bz + 0.06f * s, th * 0.7f, th * 0.7f, 0.03f * s, hi);
        }
    }

    /**
     * Перепонка между двумя радиальными кромками (root→tipA и root→tipB). Заполняется
     * сеткой чешуйчатых панелей с провисанием к центру и бегущей рябью в глубину.
     */
    private void membrane(Model3D.Batch b, float s, float sgn,
                          float rx, float ry, float ax, float ay, float cx, float cy,
                          float bz, float time, int panelId, float open, float m) {
        int R = 7;   // вдоль радиуса
        int L = 6;   // поперёк (между двумя кромками)
        // длина наибольшей кромки — для расчёта шага вдоль радиуса
        float lenA = (float) Math.hypot(ax - rx, ay - ry);
        float lenB = (float) Math.hypot(cx - rx, cy - ry);
        float radialStep = Math.max(lenA, lenB) / R;
        float cellH = radialStep * 1.55f;   // перекрытие по радиусу → сплошное полотно

        for (int i = 1; i <= R; i++) {
            float ti = i / (float) R;
            // точки на двух кромках на одном радиусе
            float pax = rx + (ax - rx) * ti, pay = ry + (ay - ry) * ti;
            float pbx = rx + (cx - rx) * ti, pby = ry + (cy - ry) * ti;
            // ширина пролёта на этом радиусе → размер ячейки с перекрытием
            float spanLen = (float) Math.hypot(pbx - pax, pby - pay);
            float cellW = Math.max(0.05f * s, spanLen / L * 1.55f);

            for (int l = 0; l <= L; l++) {
                float tl = l / (float) L;
                float mx = pax + (pbx - pax) * tl;
                float my = pay + (pby - pay) * tl;
                // провисание перепонки к центру пролёта (катенария)
                float sag = (float) Math.sin(tl * Math.PI) * 0.07f * s * ti;
                // бегущая рябь в глубину с фазовым сдвигом
                float ripple = (float) Math.sin(time * (3.4 + 3.0 * m) + panelId * 0.8 + i * 0.6 + l * 0.45)
                        * (0.025f + 0.04f * m) * s * open;
                float my2 = my - sag;
                float z = bz - 0.015f * s + ripple;

                // сплошная тёмная подложка (закрывает просветы)
                b.box(sgn * mx, my2, z - 0.02f * s, cellW * 1.05f, cellH * 1.05f, 0.022f * s, MEM_DK);
                // чешуя: чередование тонов в шахматном порядке
                int col = ((i + l + panelId) % 2 == 0) ? MEM : MEM_HI;
                if (i >= R) col = MEM_VEIN;          // тёмная задняя кромка
                b.box(sgn * mx, my2, z, cellW, cellH, 0.03f * s, col);
                // выпуклый блик-чешуйка ближе к зрителю
                if ((i + l) % 2 == 0) {
                    b.box(sgn * (mx - cellW * 0.18f), my2 + cellH * 0.12f, z + 0.022f * s,
                            cellW * 0.42f, cellH * 0.42f, 0.012f * s, MEM_SCALE);
                }
                // рельеф чешуи СО СТОРОНЫ СПИНЫ — крыло детально и сзади (изнанка)
                int backCol = ((i + l + panelId) % 2 == 0) ? MEM_DK : MEM;
                b.box(sgn * (mx + cellW * 0.16f), my2 - cellH * 0.10f, z - 0.05f * s,
                        cellW * 0.42f, cellH * 0.42f, 0.012f * s, backCol);
            }
            // прожилка-вена вдоль кромки A (рёбра жёсткости перепонки)
            b.box(sgn * pax, pay, bz - 0.01f * s, 0.035f * s, cellH * 1.1f, 0.05f * s, MEM_VEIN);
            // задний рёбро-вена (рельеф со спины)
            b.box(sgn * pax, pay, bz - 0.06f * s, 0.03f * s, cellH * 1.1f, 0.04f * s, MEM_DK);
            // зубчатая задняя кромка
            if (i >= R) {
                for (int l = 0; l <= L; l += 2) {
                    float tl = l / (float) L;
                    float mx = pax + (pbx - pax) * tl;
                    float my = pay + (pby - pay) * tl - (float) Math.sin(tl * Math.PI) * 0.07f * s * ti;
                    b.box(sgn * mx, my - cellH * 0.4f, bz - 0.01f * s,
                            cellW * 0.5f, cellH * 0.6f, 0.04f * s, MEM_VEIN);
                }
            }
        }
    }
}
