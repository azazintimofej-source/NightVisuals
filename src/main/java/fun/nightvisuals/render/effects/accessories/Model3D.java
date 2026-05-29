package fun.nightvisuals.render.effects.accessories;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/**
 * Лёгкий рендер объёмных воксель-моделей: набор затенённых кубов (cuboid'ов)
 * в мировых координатах. Каждая грань затеняется по фиксированному направлению
 * света — получается «настоящий 3D» блочный вид в стиле Minecraft.
 *
 * <p>Используется так:
 * <pre>{@code
 * Model3D.Batch b = Model3D.begin(stack, cam, x, y, z, yaw, pitch, roll);
 * b.box(ox, oy, oz, w, h, d, 0xFFRRGGBB);
 * ...
 * b.draw();
 * }</pre>
 * Несколько частей с разными осями вращения (например машущие крылья) —
 * это несколько независимых батчей со своими pivot/поворотами.</p>
 */
public final class Model3D {

    private Model3D() {}

    // затенение граней по направлению света (сверху-спереди-слева)
    private static final float SH_TOP = 1.0f;
    private static final float SH_BOTTOM = 0.5f;
    private static final float SH_FRONT = 0.92f;  // +Z
    private static final float SH_BACK = 0.66f;    // -Z
    private static final float SH_RIGHT = 0.78f;   // +X
    private static final float SH_LEFT = 0.6f;     // -X

    public static Batch begin(MatrixStack stack, Vec3d cam,
                              double x, double y, double z,
                              float yawDeg, float pitchDeg, float rollDeg) {
        stack.push();
        stack.translate(x - cam.x, y - cam.y, z - cam.z);
        stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(yawDeg));
        stack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(pitchDeg));
        stack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rollDeg));
        Matrix4f m = new Matrix4f(stack.peek().getPositionMatrix());
        return new Batch(stack, m);
    }

    public static final class Batch {
        private final MatrixStack stack;
        private final Matrix4f m;
        private final BufferBuilder buf;
        private boolean any;
        private float alpha = 1f;

        private Batch(MatrixStack stack, Matrix4f m) {
            this.stack = stack;
            this.m = m;
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.disableCull();
            RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
            this.buf = Tessellator.getInstance()
                    .begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        }

        /** Множитель прозрачности всех последующих кубов (для анимации «врубления»). */
        public Batch alpha(float a) {
            this.alpha = a < 0f ? 0f : (a > 1f ? 1f : a);
            return this;
        }

        /** Куб с центром (cx,cy,cz) и полными размерами (w,h,d), цвет 0xAARRGGBB (или RGB → непрозр.). */
        public Batch box(float cx, float cy, float cz, float w, float h, float d, int color) {
            float a = ((color >>> 24) & 0xFF);
            if (a == 0) a = 255f;
            a = a / 255f * alpha;
            float r = ((color >> 16) & 0xFF) / 255f;
            float g = ((color >> 8) & 0xFF) / 255f;
            float b = (color & 0xFF) / 255f;

            float x0 = cx - w / 2f, x1 = cx + w / 2f;
            float y0 = cy - h / 2f, y1 = cy + h / 2f;
            float z0 = cz - d / 2f, z1 = cz + d / 2f;

            face(x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, r, g, b, a, SH_TOP);     // top
            face(x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, r, g, b, a, SH_BOTTOM);  // bottom
            face(x0, y0, z1, x0, y1, z1, x1, y1, z1, x1, y0, z1, r, g, b, a, SH_FRONT);   // +Z
            face(x1, y0, z0, x1, y1, z0, x0, y1, z0, x0, y0, z0, r, g, b, a, SH_BACK);    // -Z
            face(x1, y0, z1, x1, y1, z1, x1, y1, z0, x1, y0, z0, r, g, b, a, SH_RIGHT);   // +X
            face(x0, y0, z0, x0, y1, z0, x0, y1, z1, x0, y0, z1, r, g, b, a, SH_LEFT);    // -X
            any = true;
            return this;
        }

        private void face(float ax, float ay, float az, float bx, float by, float bz,
                          float cx, float cy, float cz, float dx, float dy, float dz,
                          float r, float g, float b, float a, float sh) {
            buf.vertex(m, ax, ay, az).color(r * sh, g * sh, b * sh, a);
            buf.vertex(m, bx, by, bz).color(r * sh, g * sh, b * sh, a);
            buf.vertex(m, cx, cy, cz).color(r * sh, g * sh, b * sh, a);
            buf.vertex(m, dx, dy, dz).color(r * sh, g * sh, b * sh, a);
        }

        public void draw() {
            if (any) {
                BufferRenderer.drawWithGlobalProgram(buf.end());
            } else {
                buf.end();
            }
            RenderSystem.enableCull();
            stack.pop();
        }
    }
}
