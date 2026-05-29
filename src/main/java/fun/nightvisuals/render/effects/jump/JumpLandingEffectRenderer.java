package fun.nightvisuals.render.effects.jump;

import fun.nightvisuals.module.visuals.JumpCircles;
import fun.nightvisuals.render.color.EffectColorSampler;
import fun.nightvisuals.render.shader.JumpCircleShaderRenderer;
import net.minecraft.util.math.Vec3d;

import java.awt.Color;
import java.util.List;

public final class JumpLandingEffectRenderer {

    private static final int MAX_CIRCLES = 64;
    private static final int FLOATS_PER = 11;
    private static final float[] batchData = new float[MAX_CIRCLES * FLOATS_PER];

    private JumpLandingEffectRenderer() {}

    public static void render(JumpCircles module, List<JumpCircleRenderState> circles, Vec3d camPos) {
        if (circles.isEmpty()) return;

        boolean gradient = module.useGradient.get();
        Color jc1 = gradient ? module.colorStart.getJavaColor() : module.singleColor.getJavaColor();
        Color jc2 = gradient ? module.colorEnd.getJavaColor() : jc1;
        boolean needAdditive = isNotNearBlack(jc1) || isNotNearBlack(jc2);

        float baseRadius = module.radius.getFloat();
        float thicknessNorm = module.thicknessLines.getFloat() / 100f; // нормализуем для шейдера
        float jagged = module.jagged.get() ? 1f : 0f;
        float domeEffect = module.domeEffect.get() ? 1f : 0f;
        float time = (float) ((System.nanoTime() / 1_000_000_000.0) % 1000.0);

        int shapeType = getShapeType(module.mode.getMode());
        int count = 0;

        for (JumpCircleRenderState circle : circles) {
            if (count >= MAX_CIRCLES) break;

            float progress = (float) (System.currentTimeMillis() - circle.getStartTime()) / module.lifeTime.getInt();
            if (progress > 1f) continue;

            int color = gradient
                    ? EffectColorSampler.sample(module.colorStart.getColor(), module.colorEnd.getColor(), progress)
                    : module.singleColor.getColor();

            float r = EffectColorSampler.red(color);
            float g = EffectColorSampler.green(color);
            float b = EffectColorSampler.blue(color);
            float alpha = resolveAlpha(module.mode.getMode(), progress);

            // Размер квада = радиус * 2.5 (чтобы glow не обрезался)
            float quadSize = baseRadius * 2.5f;

            Vec3d pos = circle.getPos();
            int base = count * FLOATS_PER;
            batchData[base]      = (float) pos.x;
            batchData[base + 1]  = (float) pos.y;
            batchData[base + 2]  = (float) pos.z;
            batchData[base + 3]  = quadSize;
            batchData[base + 4]  = 0f; // rotation (не используется для кругов)
            batchData[base + 5]  = r;
            batchData[base + 6]  = g;
            batchData[base + 7]  = b;
            batchData[base + 8]  = alpha;
            batchData[base + 9]  = progress;
            batchData[base + 10] = (float) shapeType;
            count++;
        }

        if (count == 0) return;

        JumpCircleShaderRenderer.render(
                camPos, batchData, count,
                0.7f, time,
                thicknessNorm, jagged, domeEffect,
                needAdditive
        );
    }

    private static int getShapeType(String mode) {
        return switch (mode) {
            case "Обычный" -> 0;
            case "Волна" -> 1;
            case "Спираль" -> 2;
            case "Орбита" -> 3;
            default -> 0;
        };
    }

    private static float resolveAlpha(String mode, float progress) {
        if (mode.equals("Волна")) {
            return (float) Math.sin(progress * Math.PI) * 0.8f;
        }
        return 1.0f - progress;
    }

    private static boolean isNotNearBlack(Color c) {
        return (c.getRed() + c.getGreen() + c.getBlue()) > 60;
    }
}