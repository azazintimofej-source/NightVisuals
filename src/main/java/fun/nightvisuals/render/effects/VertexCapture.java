package fun.nightvisuals.render.effects;

import net.minecraft.client.render.VertexConsumer;

import java.util.ArrayList;
import java.util.List;

public class VertexCapture implements VertexConsumer {

    private final List<float[]> triangles = new ArrayList<>();

    private final float[][] quadBuffer = new float[4][];
    private int vertexCount = 0;

    @Override
    public VertexConsumer vertex(float x, float y, float z) {
        return this;
    }

    @Override
    public VertexConsumer color(int red, int green, int blue, int alpha) {
        return this;
    }

    @Override
    public VertexConsumer texture(float u, float v) {
        return this;
    }

    @Override
    public VertexConsumer overlay(int u, int v) {
        return this;
    }

    @Override
    public VertexConsumer light(int u, int v) {
        return this;
    }

    @Override
    public VertexConsumer normal(float x, float y, float z) {
        return this;
    }

    @Override
    public void vertex(float x, float y, float z,
                       int color, float u, float v,
                       int overlay, int light,
                       float normalX, float normalY, float normalZ) {

        float a = ((color >> 24) & 0xFF) / 255f;
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;

        float[] vert = new float[] {
                x, y, z,
                u, v,
                r, g, b, a,
                normalX, normalY, normalZ
        };

        quadBuffer[vertexCount % 4] = vert;
        vertexCount++;

        if (vertexCount % 4 == 0) {
            triangles.add(quadBuffer[0].clone());
            triangles.add(quadBuffer[1].clone());
            triangles.add(quadBuffer[2].clone());
            triangles.add(quadBuffer[0].clone());
            triangles.add(quadBuffer[2].clone());
            triangles.add(quadBuffer[3].clone());
        }
    }

    public List<float[]> getTriangles() {
        return triangles;
    }

    public void clear() {
        triangles.clear();
        vertexCount = 0;
    }

    public boolean isEmpty() {
        return triangles.isEmpty();
    }
}