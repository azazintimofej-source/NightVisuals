package fun.nightvisuals.render.effects;

import fun.nightvisuals.render.shader.ShaderLoader;
import fun.nightvisuals.render.shader.ShaderRegistry;

import org.lwjgl.opengl.*;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;
import java.util.List;

public final class SoulDissolveRenderer {

    private static int programId = 0;
    private static int vaoId = 0;
    private static int vboId = 0;
    private static boolean initAttempted = false;
    private static boolean valid = false;

    private static final int FLOATS_PER_VERTEX = 12;
    private static final int MAX_VERTICES = 4096;
    private static FloatBuffer cpuBuffer;

    private static int locProjMat = -1;
    private static int locModelViewMat = -1;
    private static int locDissolveProgress = -1;
    private static int locDissolveColor = -1;
    private static int locDissolveColor2 = -1;

    private SoulDissolveRenderer() {}

    private static void ensureInit() {
        if (initAttempted) return;
        initAttempted = true;

        try {
            ShaderLoader shader = ShaderRegistry.get("killeffect/dissolve", "killeffect/dissolve");

            if (!shader.isValid()) {
                System.err.println("[SoulDissolve] Shader not valid via ShaderRegistry");
                return;
            }

            programId = shader.getProgramId();

            locProjMat          = GL20.glGetUniformLocation(programId, "ProjMat");
            locModelViewMat     = GL20.glGetUniformLocation(programId, "ModelViewMat");
            locDissolveProgress = GL20.glGetUniformLocation(programId, "dissolveProgress");
            locDissolveColor    = GL20.glGetUniformLocation(programId, "dissolveColor");
            locDissolveColor2 = GL20.glGetUniformLocation(programId, "dissolveColor2");

            int locPos    = GL20.glGetAttribLocation(programId, "Position");
            int locUV     = GL20.glGetAttribLocation(programId, "UV");
            int locColor  = GL20.glGetAttribLocation(programId, "Color");
            int locNormal = GL20.glGetAttribLocation(programId, "Normal");

            vaoId = GL30.glGenVertexArrays();
            GL30.glBindVertexArray(vaoId);

            vboId = GL15.glGenBuffers();
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vboId);
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER,
                    (long) MAX_VERTICES * FLOATS_PER_VERTEX * 4, GL15.GL_DYNAMIC_DRAW);

            int stride = FLOATS_PER_VERTEX * 4;
            if (locPos >= 0)    { GL20.glEnableVertexAttribArray(locPos);    GL20.glVertexAttribPointer(locPos,    3, GL11.GL_FLOAT, false, stride, 0);  }
            if (locUV >= 0)     { GL20.glEnableVertexAttribArray(locUV);     GL20.glVertexAttribPointer(locUV,     2, GL11.GL_FLOAT, false, stride, 12); }
            if (locColor >= 0)  { GL20.glEnableVertexAttribArray(locColor);  GL20.glVertexAttribPointer(locColor,  4, GL11.GL_FLOAT, false, stride, 20); }
            if (locNormal >= 0) { GL20.glEnableVertexAttribArray(locNormal); GL20.glVertexAttribPointer(locNormal, 3, GL11.GL_FLOAT, false, stride, 36); }

            GL30.glBindVertexArray(0);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);

            cpuBuffer = MemoryUtil.memAllocFloat(MAX_VERTICES * FLOATS_PER_VERTEX);
            valid = true;
            System.out.println("[SoulDissolve] Initialized (program=" + programId + ")");

        } catch (Exception e) {
            System.err.println("[SoulDissolve] Init failed: " + e.getMessage());
            valid = false;
        }
    }

    public static boolean isAvailable() {
        ensureInit();
        return valid;
    }

    public static void render(List<float[]> vertices, float dissolveProgress, float[] dissolveColorRGB, float[] dissolveColor2RGB,
                              org.joml.Matrix4f projMatrix, org.joml.Matrix4f modelViewMatrix) {
        ensureInit();
        if (!valid) return;
        if (vertices == null || vertices.isEmpty()) return;
        if (programId == 0 || vaoId == 0 || vboId == 0) return;
        if (cpuBuffer == null) return;

        cpuBuffer.clear();
        int count = Math.min(vertices.size(), MAX_VERTICES);
        for (int i = 0; i < count; i++) {
            cpuBuffer.put(vertices.get(i));
        }
        cpuBuffer.flip();
        if (cpuBuffer.remaining() == 0) return;

        int prevProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        boolean prevBlend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean prevDepth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean prevCull  = GL11.glIsEnabled(GL11.GL_CULL_FACE);

        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);

        GL20.glUseProgram(programId);

        try (MemoryStack stack = MemoryStack.stackPush()) {
            if (locProjMat >= 0) {
                FloatBuffer fb = stack.mallocFloat(16);
                projMatrix.get(fb);
                GL20.glUniformMatrix4fv(locProjMat, false, fb);
            }
            if (locModelViewMat >= 0) {
                FloatBuffer fb = stack.mallocFloat(16);
                modelViewMatrix.get(fb);
                GL20.glUniformMatrix4fv(locModelViewMat, false, fb);
            }
        }

        if (locDissolveProgress >= 0) GL20.glUniform1f(locDissolveProgress, dissolveProgress);
        if (locDissolveColor >= 0)  GL20.glUniform3f(locDissolveColor,
                dissolveColorRGB[0], dissolveColorRGB[1], dissolveColorRGB[2]);
        if (locDissolveColor2 >= 0) GL20.glUniform3f(locDissolveColor2,
                dissolveColor2RGB[0], dissolveColor2RGB[1], dissolveColor2RGB[2]);

        GL30.glBindVertexArray(vaoId);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vboId);
        GL15.glBufferSubData(GL15.GL_ARRAY_BUFFER, 0, cpuBuffer);

        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, count);

        GL30.glBindVertexArray(0);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        GL20.glUseProgram(prevProgram);

        if (!prevBlend) GL11.glDisable(GL11.GL_BLEND);
        if (!prevDepth) GL11.glDisable(GL11.GL_DEPTH_TEST);
        if (prevCull)   GL11.glEnable(GL11.GL_CULL_FACE);
    }

    public static void cleanup() {
        if (vaoId != 0)      GL30.glDeleteVertexArrays(vaoId);
        if (vboId != 0)      GL15.glDeleteBuffers(vboId);
        if (cpuBuffer != null) MemoryUtil.memFree(cpuBuffer);
        vaoId = vboId = 0;
        programId = 0;
        cpuBuffer = null;
        valid = false;
        initAttempted = false;
    }
}