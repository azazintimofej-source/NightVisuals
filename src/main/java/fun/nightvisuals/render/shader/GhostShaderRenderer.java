package fun.nightvisuals.render.shader;

import fun.nightvisuals.cache.BillboardCache;
import fun.nightvisuals.render.color.EffectColorSampler;
import fun.nightvisuals.render.core.NVRenderSystem;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;

public final class GhostShaderRenderer {

    private static final int FLOATS_PER_VERTEX = 9;
    private static final int VERTS_PER_QUAD = 6;
    private static final int MAX_QUADS = 512;
    private static final int BUFFER_FLOATS = MAX_QUADS * VERTS_PER_QUAD * FLOATS_PER_VERTEX;

    private static int vaoId = 0;
    private static int vboId = 0;
    private static boolean gpuReady = false;
    private static FloatBuffer cpuBuffer;

    private GhostShaderRenderer() {}

    private static void ensureGpu() {
        if (gpuReady) return;

        ShaderLoader shader = ShaderRegistry.get("ghost_puff", "ghost_puff");
        if (!shader.isValid()) return;

        int pid = shader.getProgramId();
        int locPosition = GL20.glGetAttribLocation(pid, "Position");
        int locUV       = GL20.glGetAttribLocation(pid, "UV");
        int locColor    = GL20.glGetAttribLocation(pid, "Color");

        vaoId = GL30.glGenVertexArrays();
        GL30.glBindVertexArray(vaoId);

        vboId = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vboId);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, (long) BUFFER_FLOATS * 4, GL15.GL_DYNAMIC_DRAW);

        int stride = FLOATS_PER_VERTEX * 4;
        if (locPosition >= 0) {
            GL20.glEnableVertexAttribArray(locPosition);
            GL20.glVertexAttribPointer(locPosition, 3, GL11.GL_FLOAT, false, stride, 0);
        }
        if (locUV >= 0) {
            GL20.glEnableVertexAttribArray(locUV);
            GL20.glVertexAttribPointer(locUV, 2, GL11.GL_FLOAT, false, stride, 12);
        }
        if (locColor >= 0) {
            GL20.glEnableVertexAttribArray(locColor);
            GL20.glVertexAttribPointer(locColor, 4, GL11.GL_FLOAT, false, stride, 20);
        }

        GL30.glBindVertexArray(0);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);

        cpuBuffer = MemoryUtil.memAllocFloat(BUFFER_FLOATS);
        gpuReady = true;
    }

    public static boolean isAvailable() {
        ShaderLoader shader = ShaderRegistry.get("ghost_puff", "ghost_puff");
        if (!shader.isValid()) return false;
        ensureGpu();
        return gpuReady;
    }

    private static void bindShader(float glowIntensity) {
        ShaderLoader shader = ShaderRegistry.get("ghost_puff", "ghost_puff");
        shader.bind();

        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer proj = stack.mallocFloat(16);
            com.mojang.blaze3d.systems.RenderSystem.getProjectionMatrix().get(proj);
            GL20.glUniformMatrix4fv(GL20.glGetUniformLocation(shader.getProgramId(), "ProjMat"), false, proj);

            FloatBuffer mv = stack.mallocFloat(16);
            com.mojang.blaze3d.systems.RenderSystem.getModelViewMatrix().get(mv);
            GL20.glUniformMatrix4fv(GL20.glGetUniformLocation(shader.getProgramId(), "ModelViewMat"), false, mv);
        }

        shader.setUniform("glowIntensity", glowIntensity);
    }

    private static void drawBatch(int quadCount) {
        if (quadCount == 0) return;
        cpuBuffer.flip();

        GL30.glBindVertexArray(vaoId);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vboId);
        GL15.glBufferSubData(GL15.GL_ARRAY_BUFFER, 0, cpuBuffer);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, quadCount * VERTS_PER_QUAD);
        GL30.glBindVertexArray(0);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        GL20.glUseProgram(0);
    }

    public static void renderTrail(Vec3d cameraPos, float[] points, float baseRadius,
                                   int startColor, int endColor, boolean uniformSize, boolean ignoreDepth) {
        ensureGpu();
        if (!gpuReady || points.length < 4) return;

        BillboardCache.update();
        float[] right = BillboardCache.right();
        float[] up = BillboardCache.up();

        cpuBuffer.clear();
        int quadCount = 0;

        for (int i = 0; i < points.length && quadCount < MAX_QUADS; i += 4) {
            float wx = points[i]     - (float) cameraPos.x;
            float wy = points[i + 1] - (float) cameraPos.y;
            float wz = points[i + 2] - (float) cameraPos.z;
            float progress = points[i + 3];

            float tailToHead = 1.0f - progress;
            float radius = baseRadius * 1.8f * (0.85f + tailToHead * 0.15f);

            int color = EffectColorSampler.sample(startColor, endColor, progress);
            float r = EffectColorSampler.red(color);
            float g = EffectColorSampler.green(color);
            float b = EffectColorSampler.blue(color);

            float fadeIn = tailToHead * tailToHead;
            float a = EffectColorSampler.alpha(color) * (0.04f + fadeIn * 0.60f);

            float rx = right[0] * radius, ry = right[1] * radius, rz = right[2] * radius;
            float ux = up[0] * radius,    uy = up[1] * radius,    uz = up[2] * radius;

            putVertex(wx - rx - ux, wy - ry - uy, wz - rz - uz, 0, 0, r, g, b, a);
            putVertex(wx + rx - ux, wy + ry - uy, wz + rz - uz, 1, 0, r, g, b, a);
            putVertex(wx + rx + ux, wy + ry + uy, wz + rz + uz, 1, 1, r, g, b, a);
            putVertex(wx - rx - ux, wy - ry - uy, wz - rz - uz, 0, 0, r, g, b, a);
            putVertex(wx + rx + ux, wy + ry + uy, wz + rz + uz, 1, 1, r, g, b, a);
            putVertex(wx - rx + ux, wy - ry + uy, wz - rz + uz, 0, 1, r, g, b, a);
            quadCount++;
        }

        if (quadCount == 0) return;

        NVRenderSystem.setBlend(true);
        NVRenderSystem.setCull(false);
        NVRenderSystem.setDepthTest(!ignoreDepth);
        NVRenderSystem.setDepthMask(false);

        bindShader(0.25f);
        drawBatch(quadCount);
    }

    private static void putVertex(float x, float y, float z, float u, float v,
                                  float r, float g, float b, float a) {
        cpuBuffer.put(x).put(y).put(z).put(u).put(v).put(r).put(g).put(b).put(a);
    }
}