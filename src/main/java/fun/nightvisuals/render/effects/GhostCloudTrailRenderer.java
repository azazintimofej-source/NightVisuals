package fun.nightvisuals.render.effects;

import fun.nightvisuals.render.color.EffectColorSampler;
import fun.nightvisuals.render.shapes.GhostPuffRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;

public final class GhostCloudTrailRenderer {
    private GhostCloudTrailRenderer() {
    }

    public static void render(MatrixStack stack, Vec3d cameraPos, Quaternionf cameraRotation, List<SamplePoint> samples,
                              float baseSize, int startColor, int endColor, float alphaScale) {
        render(stack, cameraPos, cameraRotation, samples, baseSize, startColor, endColor, alphaScale, false);
    }

    public static void renderLite(MatrixStack stack, Vec3d cameraPos, Quaternionf cameraRotation, List<SamplePoint> samples,
                                  float baseSize, int startColor, int endColor, float alphaScale) {
        render(stack, cameraPos, cameraRotation, samples, baseSize, startColor, endColor, alphaScale, true);
    }

    private static void render(MatrixStack stack, Vec3d cameraPos, Quaternionf cameraRotation, List<SamplePoint> samples,
                               float baseSize, int startColor, int endColor, float alphaScale, boolean lite) {
        if (samples.size() < 2) {
            return;
        }

        Tessellator tessellator = Tessellator.getInstance();
        List<GhostDensityHelper.DensityPoint> source = new ArrayList<>(samples.size());
        for (SamplePoint sample : samples) {
            source.add(new GhostDensityHelper.DensityPoint(sample.x(), sample.y(), sample.z(), sample.progress()));
        }

        List<GhostDensityHelper.DensityPoint> denseSamples = GhostDensityHelper.densify(
                source,
                progress -> resolveRadius(baseSize, (float) progress),
                lite ? 0.24f : 0.16f,
                lite ? 0.018f : 0.008f,
                lite ? 0.045f : 0.020f,
                lite ? 100 : 300
        );

        for (GhostDensityHelper.DensityPoint sample : denseSamples) {
            float progress = sample.progress();
            float radius = resolveRadius(baseSize, progress);
            int color = EffectColorSampler.sample(startColor, endColor, progress);
            float alpha = EffectColorSampler.alpha(color) * alphaScale * (lite
                    ? (0.10f + (1.0f - progress) * 0.22f)
                    : (0.12f + (1.0f - progress) * 0.34f));

            stack.push();
            stack.translate(sample.x() - cameraPos.x, sample.y() - cameraPos.y, sample.z() - cameraPos.z);
            stack.multiply(cameraRotation);
            if (lite) {
                GhostPuffRenderer.drawLite(
                        stack.peek().getPositionMatrix(),
                        radius * 1.95f,
                        EffectColorSampler.red(color),
                        EffectColorSampler.green(color),
                        EffectColorSampler.blue(color),
                        alpha,
                        progress * 7.0f,
                        tessellator
                );
            } else {
                GhostPuffRenderer.drawDense(
                        stack.peek().getPositionMatrix(),
                        radius * 2.35f,
                        EffectColorSampler.red(color),
                        EffectColorSampler.green(color),
                        EffectColorSampler.blue(color),
                        alpha,
                        progress * 9.0f,
                        tessellator
                );
            }
            stack.pop();
        }
    }

    private static float resolveRadius(float baseSize, float progress) {
        float tailToHead = 1.0f - progress;
        float eased = tailToHead * tailToHead * (3.0f - 2.0f * tailToHead);
        return baseSize * (0.36f + eased * 1.12f);
    }

    public record SamplePoint(double x, double y, double z, float progress) {
    }
}