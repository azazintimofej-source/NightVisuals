package fun.nightvisuals.render.effects.jump;

import fun.nightvisuals.render.core.NVRenderSystem;
import fun.nightvisuals.render.shapes.VolumetricShapeRenderer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;

public final class JumpLandingTriangleGlyphRenderer {
    private JumpLandingTriangleGlyphRenderer() {}

    public static void render(MatrixStack ms, float size, float r, float g, float b, float alpha) {
        Tessellator tess = Tessellator.getInstance();
        Matrix4f matrix  = ms.peek().getPositionMatrix();

        float tip    = size * 1.5f;
        float filled = size * 1.1f;

        renderFilledGlyph(matrix, filled, r, g, b, alpha, tess);
        renderOutlineGlyph(matrix, size, tip, r, g, b, alpha, tess);
    }

    private static void renderFilledGlyph(Matrix4f matrix, float filledSize,
                                          float r, float g, float b, float alpha,
                                          Tessellator tess) {
        VolumetricShapeRenderer.drawTriangle3D(matrix, filledSize, r, g, b, alpha, tess);
    }

    private static void renderOutlineGlyph(Matrix4f matrix, float size, float tip,
                                           float r, float g, float b, float alpha,
                                           Tessellator tess) {
        NVRenderSystem.beginLines(1.2f, true);
        drawFaceLoop(matrix, size, tip, r, g, b, alpha, tess);
        drawSideLoop(matrix, size, tip, r, g, b, alpha, tess);
        NVRenderSystem.end();
        NVRenderSystem.begin3D(NVRenderSystem.BlendMode.ADDITIVE);
    }

    private static void drawFaceLoop(Matrix4f matrix, float size, float tip,
                                     float r, float g, float b, float alpha,
                                     Tessellator tess) {
        BufferBuilder buf = tess.begin(VertexFormat.DrawMode.DEBUG_LINE_STRIP, VertexFormats.POSITION_COLOR);
        buf.vertex(matrix,  0,     tip,  0    ).color(r, g, b, alpha);
        buf.vertex(matrix, -size,  0,   -size ).color(r, g, b, alpha);
        buf.vertex(matrix,  size,  0,   -size ).color(r, g, b, alpha);
        buf.vertex(matrix,  0,     tip,  0    ).color(r, g, b, alpha);
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    private static void drawSideLoop(Matrix4f matrix, float size, float tip,
                                     float r, float g, float b, float alpha,
                                     Tessellator tess) {
        BufferBuilder buf = tess.begin(VertexFormat.DrawMode.DEBUG_LINE_STRIP, VertexFormats.POSITION_COLOR);
        buf.vertex(matrix,  0,     tip,   0    ).color(r, g, b, alpha);
        buf.vertex(matrix,  0,     0,     size  ).color(r, g, b, alpha);
        buf.vertex(matrix,  size,  0,    -size  ).color(r, g, b, alpha);
        buf.vertex(matrix,  0,     tip,   0    ).color(r, g, b, alpha);
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }
}