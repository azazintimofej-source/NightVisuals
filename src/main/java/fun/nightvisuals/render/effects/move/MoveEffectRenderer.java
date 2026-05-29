package fun.nightvisuals.render.effects.move;

import fun.nightvisuals.module.visuals.MoveEffects;
import fun.nightvisuals.render.color.EffectColorSampler;
import fun.nightvisuals.render.shader.MoveEffectShaderRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.awt.Color;
import java.util.List;

public final class MoveEffectRenderer {

    private static final int MAX_PARTICLES = 256;
    private static final int FLOATS_PER_PARTICLE = 11;
    private static final float[] batchData = new float[MAX_PARTICLES * FLOATS_PER_PARTICLE];

    private MoveEffectRenderer() {}

    public static void render(MoveEffects module,
                              List<MoveParticleState> particles,
                              List<MoveWaveState> waves,
                              MatrixStack matrices,
                              float tickDelta) {
        MinecraftClient mc = module.mc;
        if (mc.player == null) return;
        if (!module.firstPerson.get() && mc.options.getPerspective().isFirstPerson()) return;

        boolean isWave = module.isWaveMode();
        if (isWave && waves.isEmpty()) return;
        if (!isWave && particles.isEmpty()) return;

        Vec3d cam  = mc.gameRenderer.getCamera().getPos();
        long  now  = System.currentTimeMillis();
        float life = module.lifeTime.getFloat();
        float time = (float) ((System.nanoTime() / 1_000_000_000.0) % 1000.0);

        boolean grad = module.gradient.get();
        Color mc1 = grad ? module.color1.getJavaColor() : module.solidColor.getJavaColor();
        Color mc2 = grad ? module.color2.getJavaColor() : mc1;

        float baseSize = module.size.getFloat();
        int count = 0;

        if (isWave) {
            float cameraYaw = mc.gameRenderer.getCamera().getYaw();

            for (MoveWaveState wave : waves) {
                if (count >= MAX_PARTICLES) break;
                float progress = MathHelper.clamp((now - wave.startTime) / life, 0f, 1f);
                float alpha = (1f - progress * progress) * 0.8f;
                if (alpha < 0.01f) continue;

                int col = module.sampleColor(progress);
                float r = EffectColorSampler.red(col);
                float g = EffectColorSampler.green(col);
                float b = EffectColorSampler.blue(col);

                float size = wave.isLanding ? baseSize * 3.5f : baseSize * 3.0f;
                float shapeId = wave.isLanding ? 3f : 4f;
                float rotation = wave.isLanding ? 0f : (wave.yaw - cameraYaw);

                int base = count * FLOATS_PER_PARTICLE;
                batchData[base]      = (float) wave.x;
                batchData[base + 1]  = (float) wave.y;
                batchData[base + 2]  = (float) wave.z;
                batchData[base + 3]  = size;
                batchData[base + 4]  = rotation;
                batchData[base + 5]  = r;
                batchData[base + 6]  = g;
                batchData[base + 7]  = b;
                batchData[base + 8]  = alpha;
                batchData[base + 9]  = progress;
                batchData[base + 10] = shapeId;
                count++;
            }
        } else {
            // Обычные частицы
            int shapeType = getShapeType(module.style.getMode());

            for (MoveParticleState p : particles) {
                if (count >= MAX_PARTICLES) break;
                float progress = MathHelper.clamp((now - p.startTime) / life, 0f, 1f);
                float alpha = (1f - progress * progress) * 0.8f;
                if (alpha < 0.01f) continue;

                int col = module.sampleColor(progress);
                float r = EffectColorSampler.red(col);
                float g = EffectColorSampler.green(col);
                float b = EffectColorSampler.blue(col);

                double rx = MathHelper.lerp(tickDelta, p.prevX, p.x);
                double ry = MathHelper.lerp(tickDelta, p.prevY, p.y);
                double rz = MathHelper.lerp(tickDelta, p.prevZ, p.z);
                float rot = MathHelper.lerp(tickDelta, p.prevRotation, p.rotation);
                float size = baseSize * (1f - progress * 0.4f);

                int base = count * FLOATS_PER_PARTICLE;
                batchData[base]      = (float) rx;
                batchData[base + 1]  = (float) ry;
                batchData[base + 2]  = (float) rz;
                batchData[base + 3]  = size;
                batchData[base + 4]  = rot;
                batchData[base + 5]  = r;
                batchData[base + 6]  = g;
                batchData[base + 7]  = b;
                batchData[base + 8]  = alpha;
                batchData[base + 9]  = progress;
                batchData[base + 10] = (float) shapeType;
                count++;
            }
        }

        if (count == 0) return;

        boolean needAdditive = isNotNearBlack(mc1) || isNotNearBlack(mc2);
        float glowIntensity = needAdditive ? 0.8f : 0.4f;

        MoveEffectShaderRenderer.render(cam, batchData, count, glowIntensity, time, needAdditive);
    }

    private static int getShapeType(String mode) {
        return switch (mode) {
            case "3D Треугольники" -> 0;
            case "Неон Ромб" -> 1;
            case "Призраки" -> 2;
            case "Волна" -> 3; // не используется напрямую, волны = shape 2 (cloud puffs)
            default -> 0;
        };
    }

    private static boolean isNotNearBlack(Color c) {
        return (c.getRed() + c.getGreen() + c.getBlue()) > 60;
    }
}