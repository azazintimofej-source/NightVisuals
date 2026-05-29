package fun.nightvisuals.render.shapes;

import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

public final class ConcavePolygonRenderer {
    private static final float EPSILON = 1.0E-5f;

    private ConcavePolygonRenderer() {
    }

    public static void draw(Matrix4f matrix, float[][] polygon, float r, float g, float b, float a,
                            Tessellator tess) {
        if (polygon.length < 3) {
            return;
        }

        List<Integer> indices = buildIndexOrder(polygon);
        if (indices.size() < 3) {
            return;
        }

        BufferBuilder buf = tess.begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
        while (indices.size() >= 3) {
            boolean earFound = false;
            for (int i = 0; i < indices.size(); i++) {
                int prevIndex = indices.get((i - 1 + indices.size()) % indices.size());
                int currentIndex = indices.get(i);
                int nextIndex = indices.get((i + 1) % indices.size());

                if (!isEar(polygon, indices, prevIndex, currentIndex, nextIndex)) {
                    continue;
                }

                addTriangle(buf, matrix, polygon[prevIndex], polygon[currentIndex], polygon[nextIndex], r, g, b, a);
                indices.remove(i);
                earFound = true;
                break;
            }

            if (!earFound) {
                break;
            }
        }
        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    private static List<Integer> buildIndexOrder(float[][] polygon) {
        List<Integer> indices = new ArrayList<>(polygon.length);
        boolean clockwise = signedArea(polygon) < 0.0f;
        if (clockwise) {
            for (int i = 0; i < polygon.length; i++) {
                indices.add(i);
            }
            return indices;
        }

        for (int i = polygon.length - 1; i >= 0; i--) {
            indices.add(i);
        }
        return indices;
    }

    private static float signedArea(float[][] polygon) {
        float area = 0.0f;
        for (int i = 0; i < polygon.length; i++) {
            float[] current = polygon[i];
            float[] next = polygon[(i + 1) % polygon.length];
            area += current[0] * next[1] - next[0] * current[1];
        }
        return area * 0.5f;
    }

    private static boolean isEar(float[][] polygon, List<Integer> indices, int prevIndex, int currentIndex, int nextIndex) {
        float[] prev = polygon[prevIndex];
        float[] current = polygon[currentIndex];
        float[] next = polygon[nextIndex];

        if (!isConvex(prev, current, next)) {
            return false;
        }

        for (int index : indices) {
            if (index == prevIndex || index == currentIndex || index == nextIndex) {
                continue;
            }

            if (isPointInTriangle(polygon[index], prev, current, next)) {
                return false;
            }
        }

        return true;
    }

    private static boolean isConvex(float[] prev, float[] current, float[] next) {
        float cross = cross(prev, current, next);
        return cross < -EPSILON;
    }

    private static float cross(float[] a, float[] b, float[] c) {
        float abX = b[0] - a[0];
        float abY = b[1] - a[1];
        float bcX = c[0] - b[0];
        float bcY = c[1] - b[1];
        return abX * bcY - abY * bcX;
    }

    private static boolean isPointInTriangle(float[] point, float[] a, float[] b, float[] c) {
        float d1 = sign(point, a, b);
        float d2 = sign(point, b, c);
        float d3 = sign(point, c, a);

        boolean hasNegative = d1 < -EPSILON || d2 < -EPSILON || d3 < -EPSILON;
        boolean hasPositive = d1 > EPSILON || d2 > EPSILON || d3 > EPSILON;
        return !(hasNegative && hasPositive);
    }

    private static float sign(float[] p1, float[] p2, float[] p3) {
        return (p1[0] - p3[0]) * (p2[1] - p3[1]) - (p2[0] - p3[0]) * (p1[1] - p3[1]);
    }

    private static void addTriangle(BufferBuilder buf, Matrix4f matrix, float[] p1, float[] p2, float[] p3,
                                    float r, float g, float b, float a) {
        buf.vertex(matrix, p1[0], p1[1], 0).color(r, g, b, a);
        buf.vertex(matrix, p2[0], p2[1], 0).color(r, g, b, a);
        buf.vertex(matrix, p3[0], p3[1], 0).color(r, g, b, a);
    }
}