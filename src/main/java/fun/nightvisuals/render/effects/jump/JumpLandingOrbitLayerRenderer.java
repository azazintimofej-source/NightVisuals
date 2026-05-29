package fun.nightvisuals.render.effects.jump;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.joml.Quaternionf;

public final class JumpLandingOrbitLayerRenderer {
    private JumpLandingOrbitLayerRenderer() {}

    public static void render(MatrixStack ms, int glyphCount, float orbitRadius, float yOffset,
                              float glyphSize, float rotation, float r, float g, float b, float alpha) {
        float angleStep   = (float)(Math.PI * 2 / glyphCount);
        float rotStep     = 360f / glyphCount;

        Quaternionf xRot  = RotationAxis.POSITIVE_X.rotationDegrees(rotation * 0.7f);

        for (int i = 0; i < glyphCount; i++) {
            ms.push();
            translateToOrbitPoint(ms, orbitRadius, yOffset, angleStep, i);
            rotateGlyph(ms, rotation, rotStep, i, xRot);
            JumpLandingTriangleGlyphRenderer.render(ms, glyphSize, r, g, b, alpha);
            ms.pop();
        }
    }

    private static void translateToOrbitPoint(MatrixStack ms, float orbitRadius, float yOffset,
                                              float angleStep, int index) {
        float angle = index * angleStep;
        ms.translate(
                (float) Math.cos(angle) * orbitRadius,
                yOffset,
                (float) Math.sin(angle) * orbitRadius
        );
    }

    private static void rotateGlyph(MatrixStack ms, float rotation, float rotStep,
                                    int index, Quaternionf xRot) {
        ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(rotation + index * rotStep));
        ms.multiply(xRot);
    }
}