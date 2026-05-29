package fun.nightvisuals.render.shader;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.cache.BillboardCache;
import fun.nightvisuals.render.core.NVRenderSystem;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;

public final class ParticleShaderRenderer {

    private static final int FLOATS_PER_VERTEX = 9;
    private static final int VERTS_PER_QUAD = 6;
    private static final int MAX_QUADS = 512;
    private static final int BUFFER_FLOATS = MAX_QUADS * VERTS_PER_QUAD * FLOATS_PER_VERTEX;

    private static int vaoId = 0;
    private static int vboId = 0;
    private static boolean gpuReady = false;
    private static FloatBuffer cpuBuffer;

    private ParticleShaderRenderer() {}

    public static boolean renderBatch(Vec3d cameraPos, float[] particles, int particleCount,
                                      int shapeType, boolean sphereLighting,
                                      boolean useNormalBlend, float glowIntensity) {
        ShaderLoader shader = ShaderRegistry.get("particles/particles", "particles/particles");
        if (!shader.isValid() || particleCount <= 0) return false;

        ensureGpu();
        if (!gpuReady) return false;

        BillboardCache.update();
        float[] right = BillboardCache.right();
        float[] up = BillboardCache.up();

        cpuBuffer.clear();
        int quadCount = 0;

        for (int i = 0; i < particleCount && quadCount < MAX_QUADS; i++) {
            int base = i * 9;
            float wx = particles[base]     - (float) cameraPos.x;
            float wy = particles[base + 1] - (float) cameraPos.y;
            float wz = particles[base + 2] - (float) cameraPos.z;
            float size = particles[base + 3];
            float rotationDeg = particles[base + 4];
            float r = particles[base + 5];
            float g = particles[base + 6];
            float b = particles[base + 7];
            float a = particles[base + 8];

            float rotation = (float) Math.toRadians(rotationDeg);
            float cos = (float) Math.cos(rotation);
            float sin = (float) Math.sin(rotation);

            float rx = (right[0] * cos + up[0] * sin) * size;
            float ry = (right[1] * cos + up[1] * sin) * size;
            float rz = (right[2] * cos + up[2] * sin) * size;

            float ux = (-right[0] * sin + up[0] * cos) * size;
            float uy = (-right[1] * sin + up[1] * cos) * size;
            float uz = (-right[2] * sin + up[2] * cos) * size;

            putVertex(wx - rx - ux, wy - ry - uy, wz - rz - uz, 0f, 0f, r, g, b, a);
            putVertex(wx + rx - ux, wy + ry - uy, wz + rz - uz, 1f, 0f, r, g, b, a);
            putVertex(wx + rx + ux, wy + ry + uy, wz + rz + uz, 1f, 1f, r, g, b, a);
            putVertex(wx - rx - ux, wy - ry - uy, wz - rz - uz, 0f, 0f, r, g, b, a);
            putVertex(wx + rx + ux, wy + ry + uy, wz + rz + uz, 1f, 1f, r, g, b, a);
            putVertex(wx - rx + ux, wy - ry + uy, wz - rz + uz, 0f, 1f, r, g, b, a);
            quadCount++;
        }

        if (quadCount == 0) return false;
        cpuBuffer.flip();

        NVRenderSystem.RenderState saved = NVRenderSystem.saveState();
        try {
            NVRenderSystem.begin3D(useNormalBlend ? NVRenderSystem.BlendMode.NORMAL : NVRenderSystem.BlendMode.ADDITIVE);
            com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
            com.mojang.blaze3d.systems.RenderSystem.depthMask(false);

            RenderSystem.setShader((net.minecraft.client.gl.ShaderProgram) null);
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
            shader.setUniformInt("shapeType", shapeType);
            shader.setUniform("sphereLighting", sphereLighting ? 1.0f : 0.0f);

            GL30.glBindVertexArray(vaoId);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vboId);
            GL15.glBufferSubData(GL15.GL_ARRAY_BUFFER, 0, cpuBuffer);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, quadCount * VERTS_PER_QUAD);
        } finally {
            GL30.glBindVertexArray(0);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
            GL20.glUseProgram(0);
            NVRenderSystem.end();
            saved.restore();
        }

        return true;
    }

    private static void ensureGpu() {
        if (gpuReady) return;

        ShaderLoader shader = ShaderRegistry.get("particles/particles", "particles/particles");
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

    private static void putVertex(float x, float y, float z, float u, float v,
                                  float r, float g, float b, float a) {
        cpuBuffer.put(x).put(y).put(z).put(u).put(v).put(r).put(g).put(b).put(a);
    }
}