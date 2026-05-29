package fun.nightvisuals.render.effects;

import fun.nightvisuals.render.core.NVRenderSystem;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public final class ProjectileImpactMarkerRenderer {
    private ProjectileImpactMarkerRenderer() {
    }

    public static void renderBlockMarker(Vec3d worldPos, Vec3d camPos, BlockHitResult hit, float r, float g, float b) {
        MatrixStack ms = new MatrixStack();

        NVRenderSystem.beginLines(1.5f, true);
        ms.translate(worldPos.x - camPos.x, worldPos.y - camPos.y + 0.01, worldPos.z - camPos.z);
        orientToBlockFace(ms, hit.getSide());

        Matrix4f matrix = ms.peek().getPositionMatrix();
        float size = 0.25f;

        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINE_STRIP, VertexFormats.POSITION_COLOR);
        buf.vertex(matrix, -size, 0, -size).color(r, g, b, 1f);
        buf.vertex(matrix, -size, 0, size).color(r, g, b, 1f);
        buf.vertex(matrix, size, 0, size).color(r, g, b, 1f);
        buf.vertex(matrix, size, 0, -size).color(r, g, b, 1f);
        buf.vertex(matrix, -size, 0, -size).color(r, g, b, 1f);
        BufferRenderer.drawWithGlobalProgram(buf.end());
        NVRenderSystem.end();
    }

    private static void orientToBlockFace(MatrixStack ms, Direction side) {
        if (side == Direction.UP) {
            return;
        }

        if (side == Direction.NORTH || side == Direction.SOUTH) {
            ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90));
        } else {
            ms.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(90));
        }
    }
}