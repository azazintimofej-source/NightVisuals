package fun.nightvisuals.render.effects.jump;

import fun.nightvisuals.render.color.EffectColorSampler;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

public final class JumpLandingSpiralRenderer {
    private JumpLandingSpiralRenderer() {}

    private static final int   SEGMENTS      = 120;
    private static final float INV_SEGMENTS  = 1.0f / SEGMENTS;
    private static final float SPIRAL_TURNS  = (float)(Math.PI * 10.0);

    public static void render(MatrixStack ms, float progress, float thickness,
                              float radius, int startColor, int endColor, boolean useGradient) {
        ms.push();
        ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(progress * 720f));
        Matrix4f matrix = ms.peek().getPositionMatrix();

        GL11.glLineWidth(thickness);
        BufferBuilder buf = Tessellator.getInstance()
                .begin(VertexFormat.DrawMode.DEBUG_LINE_STRIP, VertexFormats.POSITION_COLOR);

        float radiusFactor = radius * (1.0f - progress * 0.3f);

        for (int i = 0; i <= SEGMENTS; i++) {
            float t           = i * INV_SEGMENTS;
            float pointRadius = radiusFactor * t;
            float angle       = t * SPIRAL_TURNS;
            float cos         = (float) Math.cos(angle);
            float sin         = (float) Math.sin(angle);

            int color = useGradient
                    ? EffectColorSampler.sample(startColor, endColor, t)
                    : startColor;

            float cr = EffectColorSampler.red(color);
            float cg = EffectColorSampler.green(color);
            float cb = EffectColorSampler.blue(color);

            buf.vertex(matrix, cos * pointRadius, t * 0.25f, sin * pointRadius)
                    .color(cr, cg, cb, (1.0f - progress) * t);
        }

        BufferRenderer.drawWithGlobalProgram(buf.end());
        ms.pop();
    }
}