package fun.nightvisuals.render.shader;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.render.core.NVRenderSystem;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;

public final class JumpCircleShaderRenderer {

    // Position(3) + UV(2) + Color(4) + LifeProgress(1) + ShapeType(1) = 11
    private static final int FLOATS_PER_VERTEX = 11;
    private static final int VERTS_PER_QUAD = 6;
    private static final int MAX_QUADS = 64;
    private static final int BUFFER_FLOATS = MAX_QUADS * VERTS_PER_QUAD * FLOATS_PER_VERTEX;

    private static int vaoId = 0;
    private static int vboId = 0;
    private static boolean gpuReady = false;
    private static FloatBuffer cpuBuffer;

    private JumpCircleShaderRenderer() {}

    public static boolean render(Vec3d cameraPos, float[] data, int count,
                                 float glowIntensity, float time,
                                 float thickness, float jagged, float domeEffect,
                                 boolean additive) {
        ShaderLoader shader = ShaderRegistry.get("jump/jump", "jump/jump");
        if (!shader.isValid() || count <= 0) return false;

        ensureGpu();
        if (!gpuReady) return false;

        // Горизонтальный квад (лежит на земле, плоскость XZ)
        float[] right = {1f, 0f, 0f};
        float[] up    = {0f, 0f, 1f};

        cpuBuffer.clear();
        int quadCount = 0;

        for (int i = 0; i < count && quadCount < MAX_QUADS; i++) {
            int base = i * 11;
            float wx = data[base]     - (float) cameraPos.x;
            float wy = data[base + 1] - (float) cameraPos.y;
            float wz = data[base + 2] - (float) cameraPos.z;
            float size = data[base + 3];
            float rotationDeg = data[base + 4];
            float r = data[base + 5];
            float g = data[base + 6];
            float b = data[base + 7];
            float a = data[base + 8];
            float lifeProgress = data[base + 9];
            float shapeType = data[base + 10];

            // Rotation вокруг Y (для горизонтального квада)
            float rotation = (float) Math.toRadians(rotationDeg);
            float cos = (float) Math.cos(rotation);
            float sin = (float) Math.sin(rotation);

            float rx = (right[0] * cos + up[0] * sin) * size;
            float ry = 0f; // всегда на плоскости
            float rz = (right[2] * cos + up[2] * sin) * size;

            float ux = (-right[0] * sin + up[0] * cos) * size;
            float uy = 0f;
            float uz = (-right[2] * sin + up[2] * cos) * size;

            putVertex(wx - rx - ux, wy, wz - rz - uz, 0f, 0f, r, g, b, a, lifeProgress, shapeType);
            putVertex(wx + rx - ux, wy, wz + rz - uz, 1f, 0f, r, g, b, a, lifeProgress, shapeType);
            putVertex(wx + rx + ux, wy, wz + rz + uz, 1f, 1f, r, g, b, a, lifeProgress, shapeType);
            putVertex(wx - rx - ux, wy, wz - rz - uz, 0f, 0f, r, g, b, a, lifeProgress, shapeType);
            putVertex(wx + rx + ux, wy, wz + rz + uz, 1f, 1f, r, g, b, a, lifeProgress, shapeType);
            putVertex(wx - rx + ux, wy, wz - rz + uz, 0f, 1f, r, g, b, a, lifeProgress, shapeType);
            quadCount++;
        }

        if (quadCount == 0) return false;
        cpuBuffer.flip();

        NVRenderSystem.RenderState saved = NVRenderSystem.saveState();
        try {
            NVRenderSystem.begin3D(additive ? NVRenderSystem.BlendMode.ADDITIVE : NVRenderSystem.BlendMode.NORMAL);
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(false);

            RenderSystem.setShader((net.minecraft.client.gl.ShaderProgram) null);
            shader.bind();

            try (MemoryStack stack = MemoryStack.stackPush()) {
                FloatBuffer proj = stack.mallocFloat(16);
                RenderSystem.getProjectionMatrix().get(proj);
                GL20.glUniformMatrix4fv(GL20.glGetUniformLocation(shader.getProgramId(), "ProjMat"), false, proj);

                FloatBuffer mv = stack.mallocFloat(16);
                RenderSystem.getModelViewMatrix().get(mv);
                GL20.glUniformMatrix4fv(GL20.glGetUniformLocation(shader.getProgramId(), "ModelViewMat"), false, mv);
            }

            shader.setUniform("glowIntensity", glowIntensity);
            shader.setUniform("time", time);
            shader.setUniform("thickness", thickness);
            shader.setUniform("jagged", jagged);
            shader.setUniform("domeEffect", domeEffect);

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

        ShaderLoader shader = ShaderRegistry.get("jump/jump", "jump/jump");
        if (!shader.isValid()) return;

        int pid = shader.getProgramId();
        int locPosition     = GL20.glGetAttribLocation(pid, "Position");
        int locUV           = GL20.glGetAttribLocation(pid, "UV");
        int locColor        = GL20.glGetAttribLocation(pid, "Color");
        int locLifeProgress = GL20.glGetAttribLocation(pid, "LifeProgress");
        int locShapeType    = GL20.glGetAttribLocation(pid, "ShapeType");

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
        if (locLifeProgress >= 0) {
            GL20.glEnableVertexAttribArray(locLifeProgress);
            GL20.glVertexAttribPointer(locLifeProgress, 1, GL11.GL_FLOAT, false, stride, 36);
        }
        if (locShapeType >= 0) {
            GL20.glEnableVertexAttribArray(locShapeType);
            GL20.glVertexAttribPointer(locShapeType, 1, GL11.GL_FLOAT, false, stride, 40);
        }

        GL30.glBindVertexArray(0);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);

        cpuBuffer = MemoryUtil.memAllocFloat(BUFFER_FLOATS);
        gpuReady = true;
    }

    private static void putVertex(float x, float y, float z,
                                  float u, float v,
                                  float r, float g, float b, float a,
                                  float lifeProgress, float shapeType) {
        cpuBuffer.put(x).put(y).put(z)
                .put(u).put(v)
                .put(r).put(g).put(b).put(a)
                .put(lifeProgress).put(shapeType);
    }
}