package fun.nightvisuals.render.effects;

import fun.nightvisuals.render.core.NVRenderSystem;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;

import java.util.List;
import java.util.function.Function;

public final class ProjectilePathRenderer {
    private ProjectilePathRenderer() {
    }

    public static void render(List<Vec3d> points, Camera camera, Function<Float, float[]> colorSampler) {
        if (points.size() < 2) return;

        Vec3d camPos = camera.getPos();
        NVRenderSystem.beginLines(2.5f, true);

        MatrixStack ms = new MatrixStack();

        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINE_STRIP, VertexFormats.POSITION_COLOR);
        for (int i = 0; i < points.size(); i++) {
            Vec3d point = points.get(i);
            float t = (float) i / (points.size() - 1);
            float alpha = (1.0f - t) * 0.85f;
            float[] rgb = colorSampler.apply(t);
            buf.vertex(ms.peek().getPositionMatrix(),
                            (float) (point.x - camPos.x),
                            (float) (point.y - camPos.y),
                            (float) (point.z - camPos.z))
                    .color(rgb[0], rgb[1], rgb[2], alpha);
        }
        BufferRenderer.drawWithGlobalProgram(buf.end());
        NVRenderSystem.end();
    }
}