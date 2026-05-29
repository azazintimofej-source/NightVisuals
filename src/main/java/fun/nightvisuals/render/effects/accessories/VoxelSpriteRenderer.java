package fun.nightvisuals.render.effects.accessories;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Рисует пиксель-арт PNG как объёмную (2.5D) модель: текстурированные перёд/зад +
 * экструдированные боковые грани по силуэту (как 3D-модель предмета в Minecraft).
 *
 * <p>Силуэт-грани вычисляются один раз на текстуру и кэшируются ({@link Mesh}).
 * Модель ориентируется в мире (поворачивается вместе с игроком) и поддерживает
 * произвольные повороты yaw/pitch/roll для анимаций (вращение нимба, взмах крыльев).</p>
 */
public final class VoxelSpriteRenderer {

    private VoxelSpriteRenderer() {}

    private static final Map<Identifier, Mesh> CACHE = new HashMap<>();
    private static final int ALPHA_THRESHOLD = 24;

    /** Грань силуэта в локальных координатах [-0.5..0.5] (умножается на размеры при отрисовке). */
    private record Edge(float x0, float y0, float x1, float y1, float shade,
                        float r, float g, float b, float a) {}

    /** Кэш геометрии для одной текстуры. */
    public static final class Mesh {
        final int w, h;
        final Edge[] edges;
        Mesh(int w, int h, Edge[] edges) { this.w = w; this.h = h; this.edges = edges; }
    }

    public static Mesh mesh(Identifier tex) {
        Mesh cached = CACHE.get(tex);
        if (cached != null) return cached;
        Mesh built = build(tex);
        CACHE.put(tex, built);
        return built;
    }

    private static Mesh build(Identifier tex) {
        try {
            MinecraftClient mc = MinecraftClient.getInstance();
            var opt = mc.getResourceManager().getResource(tex);
            if (opt.isEmpty()) return new Mesh(1, 1, new Edge[0]);
            Resource res = opt.get();
            try (InputStream in = res.getInputStream(); NativeImage img = NativeImage.read(in)) {
                int w = img.getWidth();
                int h = img.getHeight();
                java.util.ArrayList<Edge> list = new java.util.ArrayList<>();
                for (int y = 0; y < h; y++) {
                    for (int x = 0; x < w; x++) {
                        if (alpha(img, x, y) < ALPHA_THRESHOLD) continue;
                        float[] c = rgba(img, x, y);
                        // локальные границы пикселя; image-y вниз -> мировой y вверх
                        float xl = (float) x / w - 0.5f;
                        float xr = (float) (x + 1) / w - 0.5f;
                        float yt = 0.5f - (float) y / h;
                        float yb = 0.5f - (float) (y + 1) / h;
                        if (alpha(img, x - 1, y) < ALPHA_THRESHOLD)
                            list.add(new Edge(xl, yb, xl, yt, 0.68f, c[0], c[1], c[2], c[3]));
                        if (alpha(img, x + 1, y) < ALPHA_THRESHOLD)
                            list.add(new Edge(xr, yb, xr, yt, 0.62f, c[0], c[1], c[2], c[3]));
                        if (alpha(img, x, y - 1) < ALPHA_THRESHOLD)
                            list.add(new Edge(xl, yt, xr, yt, 0.92f, c[0], c[1], c[2], c[3]));
                        if (alpha(img, x, y + 1) < ALPHA_THRESHOLD)
                            list.add(new Edge(xl, yb, xr, yb, 0.5f, c[0], c[1], c[2], c[3]));
                    }
                }
                return new Mesh(w, h, list.toArray(new Edge[0]));
            }
        } catch (Throwable t) {
            return new Mesh(1, 1, new Edge[0]);
        }
    }

    private static int alpha(NativeImage img, int x, int y) {
        if (x < 0 || y < 0 || x >= img.getWidth() || y >= img.getHeight()) return 0;
        return (img.getColorArgb(x, y) >>> 24) & 0xFF;
    }

    private static float[] rgba(NativeImage img, int x, int y) {
        int c = img.getColorArgb(x, y); // 0xAARRGGBB
        float a = ((c >>> 24) & 0xFF) / 255f;
        float r = ((c >> 16) & 0xFF) / 255f;
        float g = ((c >> 8) & 0xFF) / 255f;
        float b = (c & 0xFF) / 255f;
        return new float[]{r, g, b, a};
    }

    /**
     * Отрисовать объёмный спрайт.
     *
     * @param yawDeg   поворот вокруг вертикали (обычно bodyYaw игрока + локальный спин)
     * @param pitchDeg наклон вокруг X (взмах/наклон)
     * @param rollDeg  крен вокруг Z
     * @param depth    толщина модели в блоках
     */
    public static void draw(MatrixStack stack, Vec3d cam,
                            double x, double y, double z,
                            Identifier tex, Mesh mesh,
                            float width, float height, float depth,
                            float yawDeg, float pitchDeg, float rollDeg,
                            int argb) {
        float tr = ((argb >> 16) & 0xFF) / 255f;
        float tg = ((argb >> 8) & 0xFF) / 255f;
        float tb = (argb & 0xFF) / 255f;
        float ta = ((argb >> 24) & 0xFF) / 255f;

        stack.push();
        stack.translate(x - cam.x, y - cam.y, z - cam.z);
        stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(yawDeg));
        stack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(pitchDeg));
        stack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rollDeg));

        Matrix4f m = stack.peek().getPositionMatrix();
        float hw = width / 2f, hh = height / 2f, hd = depth / 2f;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();

        // ---- перёд + зад (текстура) ----
        RenderSystem.setShaderTexture(0, tex);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);
        BufferBuilder buf = Tessellator.getInstance()
                .begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        // фронт (нормаль +Z) — полная яркость
        buf.vertex(m, -hw, -hh, hd).texture(0f, 1f).color(tr, tg, tb, ta);
        buf.vertex(m, hw, -hh, hd).texture(1f, 1f).color(tr, tg, tb, ta);
        buf.vertex(m, hw, hh, hd).texture(1f, 0f).color(tr, tg, tb, ta);
        buf.vertex(m, -hw, hh, hd).texture(0f, 0f).color(tr, tg, tb, ta);
        // зад (нормаль -Z) — чуть темнее
        float bk = 0.75f;
        buf.vertex(m, -hw, -hh, -hd).texture(0f, 1f).color(tr * bk, tg * bk, tb * bk, ta);
        buf.vertex(m, -hw, hh, -hd).texture(0f, 0f).color(tr * bk, tg * bk, tb * bk, ta);
        buf.vertex(m, hw, hh, -hd).texture(1f, 0f).color(tr * bk, tg * bk, tb * bk, ta);
        buf.vertex(m, hw, -hh, -hd).texture(1f, 1f).color(tr * bk, tg * bk, tb * bk, ta);
        BufferRenderer.drawWithGlobalProgram(buf.end());

        // ---- боковые грани (цвет пикселей) ----
        if (mesh.edges.length > 0) {
            RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
            BufferBuilder eb = Tessellator.getInstance()
                    .begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
            for (Edge e : mesh.edges) {
                float r = e.r * tr * e.shade;
                float g = e.g * tg * e.shade;
                float b = e.b * tb * e.shade;
                float a = e.a * ta;
                float ax = e.x0 * width, ay = e.y0 * height;
                float bx = e.x1 * width, by = e.y1 * height;
                eb.vertex(m, ax, ay, -hd).color(r, g, b, a);
                eb.vertex(m, bx, by, -hd).color(r, g, b, a);
                eb.vertex(m, bx, by, hd).color(r, g, b, a);
                eb.vertex(m, ax, ay, hd).color(r, g, b, a);
            }
            BufferRenderer.drawWithGlobalProgram(eb.end());
        }

        RenderSystem.enableCull();
        stack.pop();
    }
}
