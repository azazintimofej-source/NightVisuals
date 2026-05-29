package fun.nightvisuals.render.effects.jump;

import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

public final class JumpLandingRingRenderer {
    private JumpLandingRingRenderer() {}

    private static final int   SMOOTH_SEGMENTS  = 100;
    private static final int   JAGGED_SEGMENTS  = 180;
    private static final float TWO_PI           = (float)(Math.PI * 2);
    private static final float SMOOTH_STEP      = TWO_PI / SMOOTH_SEGMENTS;
    private static final float JAGGED_STEP      = TWO_PI / JAGGED_SEGMENTS;

    private static final float JAGGED_OUTER     = 0.04f;
    private static final float JAGGED_INNER     = 0.08f;

    public static void renderSmooth(Matrix4f matrix, float radius, float thickness,
                                    float r, float g, float b, float alpha) {
        GL11.glLineWidth(thickness);
        BufferBuilder buf = Tessellator.getInstance()
                .begin(VertexFormat.DrawMode.DEBUG_LINE_STRIP, VertexFormats.POSITION_COLOR);

        for (int i = 0; i <= SMOOTH_SEGMENTS; i++) {
            float angle = i * SMOOTH_STEP;
            buf.vertex(matrix, (float) Math.cos(angle) * radius, 0, (float) Math.sin(angle) * radius)
                    .color(r, g, b, alpha);
        }

        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    public static void renderJagged(Matrix4f matrix, float radius,
                                    float r, float g, float b, float alpha) {
        BufferBuilder buf = Tessellator.getInstance()
                .begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);

        for (int i = 0; i <= JAGGED_SEGMENTS; i++) {
            float angle        = i * JAGGED_STEP;
            float cos          = (float) Math.cos(angle);
            float sin          = (float) Math.sin(angle);
            float jaggedOffset = (i % 2 == 0) ? JAGGED_OUTER : -JAGGED_OUTER;

            buf.vertex(matrix, cos * (radius + jaggedOffset), 0, sin * (radius + jaggedOffset))
                    .color(r, g, b, alpha);
            buf.vertex(matrix, cos * (radius - JAGGED_INNER), 0, sin * (radius - JAGGED_INNER))
                    .color(r, g, b, 0f);
        }

        BufferRenderer.drawWithGlobalProgram(buf.end());
    }
}