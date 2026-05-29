package fun.nightvisuals.render.effects.accessories;

import net.minecraft.util.Identifier;

/**
 * Плащ на спине с тканевой физикой и белым лунным лого (NightVisuals).
 *
 * <p>Плащ собран сеткой ячеек {@code COLS × ROWS}. Каждая ячейка получает смещение по
 * глубине и высоте из простой модели ткани:
 * <ul>
 *   <li><b>гравитация</b> — в покое полотно висит вниз с лёгким отклонением назад;</li>
 *   <li><b>инерция движения</b> — при беге/полёте подол отстаёт, поднимается и уходит назад
 *       (нижние ряды сильнее — эффект «развевается»);</li>
 *   <li><b>волна-флаттер</b> — бегущая по ткани рябь (синус с фазовым сдвигом по ряду/столбцу),
 *       амплитуда растёт к низу и от скорости;</li>
 *   <li><b>боковое колыхание</b> — лёгкое смещение по X, чтобы ткань «дышала».</li>
 * </ul>
 * Лунное лого «впечатано» в полотно: ячейки, попавшие в маску полумесяца, красятся белым и
 * двигаются вместе с тканью.</p>
 */
public class CapeAccessory extends Accessory {

    private static final Identifier TEX = Identifier.of("nightvisuals", "textures/accessories/cape.png");

    private static final int CLOTH    = 0xFF0B0B11;   // основное чёрное полотно
    private static final int CLOTH_HI = 0xFF1B1B27;   // блик складки
    private static final int CLOTH_DK = 0xFF050507;   // тень/изнанка
    private static final int TRIM     = 0xFF2C2540;   // тёмно-фиолетовая кайма
    private static final int MOON     = 0xFFF4F6FF;   // белая луна
    private static final int MOON_DK  = 0xFFC9CEE6;   // тень луны (изнанка)

    private static final int COLS = 11;
    private static final int ROWS = 15;

    public CapeAccessory() {
        super("Плащ", "Плащ с физикой и лунным лого", TEX, 36, 52);
    }

    @Override
    public void render(AccessoryContext ctx) {
        float open = ctx.appear();
        float m = ctx.motion();
        float full = ctx.scale;
        float s = full * 0.55f;

        double baseY = ctx.headY - 0.42 * full;       // у плеч/лопаток
        float yaw = -ctx.bodyYaw;                       // висит на корпусе
        float backZ = -0.20f * full;                    // позади спины

        Model3D.Batch b = Model3D.begin(ctx.matrices, ctx.camera, ctx.x, baseY, ctx.z, yaw, 0f, 0f);
        b.alpha(open);

        float halfW = 0.42f * s;       // полуширина у плеч
        float length = 1.18f * s;      // длина до-ниже-попы
        float cellW = (halfW * 2f) / COLS * 1.12f;
        float cellH = length / ROWS * 1.18f;

        float flSpeed = 3.0f + 6.5f * m;

        for (int r = 0; r <= ROWS; r++) {
            float tv = r / (float) ROWS;               // 0 верх .. 1 низ
            // ткань чуть сужается к низу (трапеция плаща)
            float rowHalf = halfW * (1f - 0.18f * tv);
            float py = -tv * length;

            // === ФИЗИКА РЯДА ===
            // покой: висит вниз, низ слегка отведён назад
            float restZ = -(0.02f + 0.10f * tv) * s;
            // инерция движения: подол отстаёт назад и поднимается
            float moveZ = -m * (0.10f + 0.85f * tv) * s;
            float moveLift = m * (0.55f * tv * tv) * s;   // нижние ряды поднимаются
            // бегущая волна вниз по ткани
            float wave = (float) Math.sin(ctx.time * flSpeed - r * 0.55) * (0.015f + 0.06f * m) * (0.25f + tv) * s;
            float rowZ = backZ + restZ + moveZ + wave;
            float rowY = py + moveLift;

            for (int c = 0; c <= COLS; c++) {
                float tu = c / (float) COLS;            // 0..1 по ширине
                float px = (tu - 0.5f) * 2f * rowHalf;

                // боковое колыхание + рябь по столбцам (фаза по краям)
                float edge = Math.abs(tu - 0.5f) * 2f;  // 0 центр .. 1 край
                float ripple = (float) Math.sin(ctx.time * (flSpeed * 0.8f) + c * 0.7 - r * 0.4)
                        * (0.01f + 0.035f * m) * (0.3f + tv) * edge * s;
                float zc = rowZ + ripple;
                float xc = px + (float) Math.sin(ctx.time * 1.6 + r * 0.3) * 0.015f * s * tv;
                float yc = rowY;

                // складки: тон зависит от фазы волны (псевдо-объём)
                float fold = (float) Math.sin(ctx.time * (flSpeed * 0.8f) + c * 0.9 - r * 0.5);
                int cloth = fold > 0.45f ? CLOTH_HI : (fold < -0.45f ? CLOTH_DK : CLOTH);

                // маска лунного лого (впечатана в полотно)
                boolean moon = inMoon(tu, tv);
                int front = moon ? MOON : cloth;
                int back  = moon ? MOON_DK : CLOTH_DK;

                // тело полотна (тонкая панель) + изнанка для детализации сзади
                b.box(xc, yc, zc, cellW, cellH, 0.022f * s, front);
                b.box(xc, yc, zc - 0.03f * s, cellW * 1.04f, cellH * 1.04f, 0.018f * s, back);
            }

            // боковая кайма по краям ряда
            b.box(-rowHalf, rowY, rowZ, 0.03f * s, cellH, 0.05f * s, TRIM);
            b.box(rowHalf, rowY, rowZ, 0.03f * s, cellH, 0.05f * s, TRIM);
        }

        // воротник-крепление у плеч
        b.box(0f, 0.04f * s, backZ + 0.02f * s, halfW * 1.4f, 0.10f * s, 0.10f * s, TRIM);
        b.box(0f, 0.04f * s, backZ + 0.07f * s, halfW * 1.1f, 0.06f * s, 0.03f * s, CLOTH_HI);

        b.draw();
    }

    /** Маска заполненного полумесяца в UV-пространстве полотна (u вправо, v вниз). */
    private boolean inMoon(float u, float v) {
        // переводим в условные «блоки» с поправкой на вытянутость полотна
        float ax = (u - 0.46f);
        float ay = (v - 0.42f) * 0.72f;        // полотно выше ширины — сжимаем по Y
        float ro = 0.30f;
        float dO = (float) Math.hypot(ax, ay);
        // вырезающий круг смещён вправо-вверх → серп
        float bx = (u - 0.62f);
        float by = (v - 0.40f) * 0.72f;
        float ri = 0.26f;
        float dI = (float) Math.hypot(bx, by);
        return dO <= ro && dI >= ri;
    }
}
