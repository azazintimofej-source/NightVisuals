package fun.nightvisuals.render.effects.blockoverlay;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.module.visuals.BlockOverlay;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import org.joml.Matrix4f;

import java.awt.Color;

public class BlockOverlayUtils {

    private static final float[][] EDGE_BUFFER = new float[12][6];

    public static String getNormalizedMode() {
        String mode = BlockOverlay.style.getMode();
        if (mode == null) return "Plasma";
        return switch (mode) {
            case "Плазма" -> "Plasma";
            case "Плазма 2" -> "Plasma 2";
            case "Пульс" -> "Pulse";
            case "Неон" -> "Neon";
            case "Галактика" -> "Galaxy";
            case "Волны" -> "Waves";
            case "Звёзды" -> "Stars";
            default -> mode;
        };
    }

    public static float getActiveScale() {
        String m = getNormalizedMode();
        if (m.equalsIgnoreCase("Waves")) return BlockOverlay.wavesScale.getFloat();
        if (m.equalsIgnoreCase("Plasma") || m.equalsIgnoreCase("Plasma 2")) return BlockOverlay.plasmaScale.getFloat();
        return BlockOverlay.fillScale.getFloat();
    }

    public static Color getActiveColor1() {
        return BlockOverlay.gradient.get() ? BlockOverlay.color1.getJavaColor() : new Color(BlockOverlay.solidColor.getColor());
    }

    public static Color getActiveColor2() {
        return BlockOverlay.gradient.get() ? BlockOverlay.color2.getJavaColor() : new Color(BlockOverlay.solidColor.getColor());
    }

    public static float smoothstep(float e0, float e1, float x) {
        float t = Math.max(0, Math.min(1, (x - e0) / (e1 - e0)));
        return t * t * (3f - 2f * t);
    }

    public static float easeInOut(float t) {
        return (float) (-(Math.cos(Math.PI * t) - 1.0) / 2.0);
    }

    public static float fract(double v) {
        return (float) (v - Math.floor(v));
    }

    public static float hash(float s) {
        return fract(Math.sin(s * 12.9898) * 43758.5453);
    }

    public static float hash2(float s) {
        return fract(Math.sin(s * 78.233) * 43758.5453);
    }

    public static float hash3(float s) {
        return fract(Math.sin(s * 45.164) * 43758.5453);
    }

    public static float cpuPlasma(float x, float y, float z, float t) {
        float v1 = (float) Math.sin(x * 2.0 + t * 1.3);
        float v2 = (float) Math.sin(y * 2.5 + t * 1.1);
        float v3 = (float) Math.sin((x + y + z) * 1.5 + t * 0.9);
        float v4 = (float) Math.sin(Math.sqrt(x * x + z * z + 1.0) * 2.0 + t * 0.7);
        return (v1 + v2 + v3 + v4 + 4f) / 8f;
    }

    public static float outlineBlinkMul(float time) {
        if (!BlockOverlay.outlineBlink.get()) return 1.0f;
        return 0.5f + 0.5f * (float) Math.sin(time * 3.0);
    }

    public static float outlineColorMix(float time) {
        if (!BlockOverlay.outlineBlink.get()) return 0.5f;
        return 0.5f + 0.5f * (float) Math.sin(time * 2.0);
    }

    public static boolean isCameraTooCloseToShape(VoxelShape shape, BlockPos pos, Vec3d cam, float expand) {
        final double localX = cam.x - pos.getX();
        final double localY = cam.y - pos.getY();
        final double localZ = cam.z - pos.getZ();
        final boolean[] tooClose = {false};
        final double nearThresholdSq = 0.14 * 0.14;

        shape.forEachBox((x0, y0, z0, x1, y1, z1) -> {
            if (tooClose[0]) return;
            double minX = x0 - expand, minY = y0 - expand, minZ = z0 - expand;
            double maxX = x1 + expand, maxY = y1 + expand, maxZ = z1 + expand;
            boolean inside = localX >= minX && localX <= maxX && localY >= minY && localY <= maxY && localZ >= minZ && localZ <= maxZ;
            if (inside) { tooClose[0] = true; return; }
            double dx = localX < minX ? minX - localX : (localX > maxX ? localX - maxX : 0.0);
            double dy = localY < minY ? minY - localY : (localY > maxY ? localY - maxY : 0.0);
            double dz = localZ < minZ ? minZ - localZ : (localZ > maxZ ? localZ - maxZ : 0.0);
            tooClose[0] = dx * dx + dy * dy + dz * dz < nearThresholdSq;
        });
        return tooClose[0];
    }

    public static float[][] boxEdges(float x0, float y0, float z0, float x1, float y1, float z1) {
        float[][] e = EDGE_BUFFER;
        e[0][0]=x0;e[0][1]=y0;e[0][2]=z0; e[0][3]=x1;e[0][4]=y0;e[0][5]=z0;
        e[1][0]=x1;e[1][1]=y0;e[1][2]=z0; e[1][3]=x1;e[1][4]=y0;e[1][5]=z1;
        e[2][0]=x1;e[2][1]=y0;e[2][2]=z1; e[2][3]=x0;e[2][4]=y0;e[2][5]=z1;
        e[3][0]=x0;e[3][1]=y0;e[3][2]=z1; e[3][3]=x0;e[3][4]=y0;e[3][5]=z0;
        e[4][0]=x0;e[4][1]=y1;e[4][2]=z0; e[4][3]=x1;e[4][4]=y1;e[4][5]=z0;
        e[5][0]=x1;e[5][1]=y1;e[5][2]=z0; e[5][3]=x1;e[5][4]=y1;e[5][5]=z1;
        e[6][0]=x1;e[6][1]=y1;e[6][2]=z1; e[6][3]=x0;e[6][4]=y1;e[6][5]=z1;
        e[7][0]=x0;e[7][1]=y1;e[7][2]=z1; e[7][3]=x0;e[7][4]=y1;e[7][5]=z0;
        e[8][0]=x0;e[8][1]=y0;e[8][2]=z0; e[8][3]=x0;e[8][4]=y1;e[8][5]=z0;
        e[9][0]=x1;e[9][1]=y0;e[9][2]=z0; e[9][3]=x1;e[9][4]=y1;e[9][5]=z0;
        e[10][0]=x1;e[10][1]=y0;e[10][2]=z1;e[10][3]=x1;e[10][4]=y1;e[10][5]=z1;
        e[11][0]=x0;e[11][1]=y0;e[11][2]=z1;e[11][3]=x0;e[11][4]=y1;e[11][5]=z1;
        return e;
    }

    public static void drawEdges(BufferBuilder b, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, float r, float g, float bl, float a) {
        float[][] e = boxEdges(x0, y0, z0, x1, y1, z1);
        for (float[] ed : e) {
            b.vertex(m, ed[0], ed[1], ed[2]).color(r, g, bl, a);
            b.vertex(m, ed[3], ed[4], ed[5]).color(r, g, bl, a);
        }
    }

    public static void drawFaces(BufferBuilder b, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, float r, float g, float bl, float a) {
        b.vertex(m,x0,y0,z0).color(r,g,bl,a); b.vertex(m,x1,y0,z0).color(r,g,bl,a);
        b.vertex(m,x1,y0,z1).color(r,g,bl,a); b.vertex(m,x0,y0,z1).color(r,g,bl,a);
        b.vertex(m,x0,y1,z0).color(r,g,bl,a); b.vertex(m,x0,y1,z1).color(r,g,bl,a);
        b.vertex(m,x1,y1,z1).color(r,g,bl,a); b.vertex(m,x1,y1,z0).color(r,g,bl,a);
        b.vertex(m,x0,y0,z0).color(r,g,bl,a); b.vertex(m,x0,y1,z0).color(r,g,bl,a);
        b.vertex(m,x1,y1,z0).color(r,g,bl,a); b.vertex(m,x1,y0,z0).color(r,g,bl,a);
        b.vertex(m,x0,y0,z1).color(r,g,bl,a); b.vertex(m,x1,y0,z1).color(r,g,bl,a);
        b.vertex(m,x1,y1,z1).color(r,g,bl,a); b.vertex(m,x0,y1,z1).color(r,g,bl,a);
        b.vertex(m,x0,y0,z0).color(r,g,bl,a); b.vertex(m,x0,y0,z1).color(r,g,bl,a);
        b.vertex(m,x0,y1,z1).color(r,g,bl,a); b.vertex(m,x0,y1,z0).color(r,g,bl,a);
        b.vertex(m,x1,y0,z0).color(r,g,bl,a); b.vertex(m,x1,y1,z0).color(r,g,bl,a);
        b.vertex(m,x1,y1,z1).color(r,g,bl,a); b.vertex(m,x1,y0,z1).color(r,g,bl,a);
    }

    public static void drawGlowEdges(Tessellator ts, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, float r, float g, float bl, float alpha, float baseW, int layers) {
        float denom = Math.max(1.0f, layers - 1.0f);
        for (int layer = layers - 1; layer >= 0; layer--) {
            float t = layer / denom;
            float w = baseW * (1f + t * 0.95f);
            float a = alpha * (1f - t * 0.85f);
            RenderSystem.lineWidth(w);
            BufferBuilder b = ts.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
            drawEdges(b, m, x0, y0, z0, x1, y1, z1, r, g, bl, a);
            BufferRenderer.drawWithGlobalProgram(b.end());
        }
    }

    public static void drawSegEdges(Tessellator ts, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, float time, float r1, float g1, float b1, float r2, float g2, float b2, float alpha, float lw, int segs) {
        float[][] edges = boxEdges(x0, y0, z0, x1, y1, z1);
        RenderSystem.lineWidth(lw);
        BufferBuilder b = ts.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        for (int e = 0; e < 12; e++) {
            float ex0 = edges[e][0], ey0 = edges[e][1], ez0 = edges[e][2];
            float ex1 = edges[e][3], ey1 = edges[e][4], ez1 = edges[e][5];
            for (int s = 0; s < segs; s++) {
                float t0 = (float) s / segs, t1 = (float) (s + 1) / segs;
                float wave = (float) (0.5 + 0.5 * Math.sin((t0 + e * 0.3f) * 6.2832 - time * 3.0));
                float cm = (float) (0.5 + 0.5 * Math.sin(time * 2.0 + e * 0.5));
                float cr = r1 + (r2 - r1) * cm, cg = g1 + (g2 - g1) * cm, cb = b1 + (b2 - b1) * cm;
                b.vertex(m, ex0 + (ex1 - ex0) * t0, ey0 + (ey1 - ey0) * t0, ez0 + (ez1 - ez0) * t0).color(cr, cg, cb, wave * alpha);
                b.vertex(m, ex0 + (ex1 - ex0) * t1, ey0 + (ey1 - ey0) * t1, ez0 + (ez1 - ez0) * t1).color(cr, cg, cb, wave * alpha);
            }
        }
        BufferRenderer.drawWithGlobalProgram(b.end());
    }

    public static float[] fp(int face, float x0, float y0, float z0, float sx, float sy, float sz, float u, float v) {
        return switch (face) {
            case 0 -> new float[]{x0 + sx * u, y0,      z0 + sz * v};
            case 1 -> new float[]{x0 + sx * u, y0 + sy, z0 + sz * v};
            case 2 -> new float[]{x0 + sx * u, y0 + sy * v, z0};
            case 3 -> new float[]{x0 + sx * u, y0 + sy * v, z0 + sz};
            case 4 -> new float[]{x0,          y0 + sy * u, z0 + sz * v};
            default -> new float[]{x0 + sx,     y0 + sy * u, z0 + sz * v};
        };
    }

    public static void addStarCircle(BufferBuilder b, Matrix4f m, int face, float px, float py, float pz, float radius, float cr, float cg, float cb, float al) {
        float off = 0.002f;
        int segs = 8;
        for (int i = 0; i < segs; i++) {
            float a1 = (float)(i * 2 * Math.PI / segs);
            float a2 = (float)((i + 1) * 2 * Math.PI / segs);
            float c1x = (float)Math.cos(a1) * radius, c1y = (float)Math.sin(a1) * radius;
            float c2x = (float)Math.cos(a2) * radius, c2y = (float)Math.sin(a2) * radius;
            switch (face) {
                case 0 -> { b.vertex(m,px-off,py,pz).color(cr,cg,cb,al); b.vertex(m,px-off,py+c1y,pz+c1x).color(cr,cg,cb,al*0.6f); b.vertex(m,px-off,py+c2y,pz+c2x).color(cr,cg,cb,al*0.6f); }
                case 1 -> { b.vertex(m,px+off,py,pz).color(cr,cg,cb,al); b.vertex(m,px+off,py+c1y,pz+c1x).color(cr,cg,cb,al*0.6f); b.vertex(m,px+off,py+c2y,pz+c2x).color(cr,cg,cb,al*0.6f); }
                case 2 -> { b.vertex(m,px,py-off,pz).color(cr,cg,cb,al); b.vertex(m,px+c1x,py-off,pz+c1y).color(cr,cg,cb,al*0.6f); b.vertex(m,px+c2x,py-off,pz+c2y).color(cr,cg,cb,al*0.6f); }
                case 3 -> { b.vertex(m,px,py+off,pz).color(cr,cg,cb,al); b.vertex(m,px+c1x,py+off,pz+c1y).color(cr,cg,cb,al*0.6f); b.vertex(m,px+c2x,py+off,pz+c2y).color(cr,cg,cb,al*0.6f); }
                case 4 -> { b.vertex(m,px,py,pz-off).color(cr,cg,cb,al); b.vertex(m,px+c1x,py+c1y,pz-off).color(cr,cg,cb,al*0.6f); b.vertex(m,px+c2x,py+c2y,pz-off).color(cr,cg,cb,al*0.6f); }
                default -> { b.vertex(m,px,py,pz+off).color(cr,cg,cb,al); b.vertex(m,px+c1x,py+c1y,pz+off).color(cr,cg,cb,al*0.6f); b.vertex(m,px+c2x,py+c2y,pz+off).color(cr,cg,cb,al*0.6f); }
            }
        }
    }
}
