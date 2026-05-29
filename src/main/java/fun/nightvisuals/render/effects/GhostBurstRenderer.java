package fun.nightvisuals.render.effects;

import fun.nightvisuals.render.shapes.VolumetricShapeRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Quaternionf;

public final class GhostBurstRenderer {
    private GhostBurstRenderer() {
    }

    public static void renderRipple(MatrixStack matrices, Quaternionf cameraRotation, float progress, float size, float r, float g, float b, float a,
                                    Tessellator tessellator) {
        float radius = progress * size * 3.0f;
        float cloudSize = size * 1.2f * (1.0f - progress * 0.5f);
        renderPolarBurst(matrices, cameraRotation, radius, cloudSize, 0, 360, 25, 1.0f, r, g, b, a, tessellator);
    }

    public static void renderSlash(MatrixStack matrices, Quaternionf cameraRotation, float progress, float size, float r, float g, float b, float a,
                                   Tessellator tessellator) {
        float width = size * (1.0f + progress);
        float cloudSize = size * 1.2f * (1.0f - progress * 0.5f);
        for (int degrees = -60; degrees <= 60; degrees += 15) {
            float radians = (float) Math.toRadians(degrees);
            float cx = (float) Math.sin(radians) * width;
            float cz = (float) (Math.cos(radians) - 1.0) * width * 0.6f;
            renderPuff(matrices, cameraRotation, cx, cz, cloudSize, r, g, b, a, tessellator);
        }
    }

    private static void renderPolarBurst(MatrixStack matrices, Quaternionf cameraRotation, float radius, float cloudSize,
                                         int fromDegrees, int toDegrees, int step, float alphaFactor,
                                         float r, float g, float b, float a, Tessellator tessellator) {
        for (int degrees = fromDegrees; degrees < toDegrees; degrees += step) {
            float radians = (float) Math.toRadians(degrees);
            float cx = (float) Math.cos(radians) * radius;
            float cz = (float) Math.sin(radians) * radius;
            renderPuff(matrices, cameraRotation, cx, cz, cloudSize, r, g, b, a * alphaFactor, tessellator);
        }
    }

    private static void renderPuff(MatrixStack matrices, Quaternionf cameraRotation, float x, float z, float cloudSize,
                                   float r, float g, float b, float a, Tessellator tessellator) {
        matrices.push();
        matrices.translate(x, 0, z);
        matrices.multiply(cameraRotation);
        VolumetricShapeRenderer.drawGhostCloud(matrices.peek().getPositionMatrix(), cloudSize, r, g, b, a * 0.45f, tessellator);
        matrices.pop();
    }
}