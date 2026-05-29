package fun.nightvisuals.render.shader;

import org.joml.Matrix4f;
import org.lwjgl.opengl.GL20;

import java.awt.Color;

public final class BlockOverlayShaderRenderer {

    private static final String DIR = "bloom/blockoverlay/";
    private static final String VERT = DIR + "blockoverlay";

    public void ensureInitialized() {
        // Загрузка через ShaderRegistry
    }

    public int getProgramForMode(String mode) {
        ShaderLoader shader = switch (mode) {
            case "Plasma"   -> ShaderRegistry.get(DIR + "plasma",  VERT);
            case "Plasma 2" -> ShaderRegistry.get(DIR + "plasma2", VERT);
            case "Pulse"    -> ShaderRegistry.get(DIR + "pulse",   VERT);
            case "Neon"     -> ShaderRegistry.get(DIR + "neon",    VERT);
            case "Galaxy"   -> ShaderRegistry.get(DIR + "galaxy",  VERT);
            case "Waves"    -> ShaderRegistry.get(DIR + "waves",   VERT);
            case "Stars"    -> ShaderRegistry.get(DIR + "stars",   VERT);
            default -> null;
        };
        return shader != null && shader.isValid() ? shader.getProgramId() : 0;
    }

    public boolean isBloomReady() {
        return ShaderRegistry.get(DIR + "blockoverlay_bloom_blur").isValid()
                && ShaderRegistry.get(DIR + "blockoverlay_bloom_composite").isValid();
    }

    public void applyOverlayUniforms(int program, float time, Color c1, Color c2,
                                     float intensity, float fill, float scale,
                                     float minX, float minY, float minZ,
                                     float maxX, float maxY, float maxZ) {
        uniform1f(program, "uTime", time);
        uniform3f(program, "uC1", c1.getRed() / 255f, c1.getGreen() / 255f, c1.getBlue() / 255f);
        uniform3f(program, "uC2", c2.getRed() / 255f, c2.getGreen() / 255f, c2.getBlue() / 255f);
        uniform1f(program, "uInt", intensity);
        uniform1f(program, "uFill", fill);
        uniform1f(program, "uScale", scale);
        uniform3f(program, "uMin", minX, minY, minZ);
        uniform3f(program, "uMax", maxX, maxY, maxZ);
    }

    public void bindBlurProgram(float dirX, float dirY, float width, float height) {
        ShaderLoader blur = ShaderRegistry.get(DIR + "blockoverlay_bloom_blur");
        blur.bind();
        uniform2f(blur.getProgramId(), "dir", dirX, dirY);
        uniform2f(blur.getProgramId(), "res", width, height);
        uniform1i(blur.getProgramId(), "tex", 0);
    }

    public void bindCompositeProgram(float strength) {
        ShaderLoader comp = ShaderRegistry.get(DIR + "blockoverlay_bloom_composite");
        comp.bind();
        uniform1f(comp.getProgramId(), "str", strength);
        uniform1i(comp.getProgramId(), "tex", 0);
    }

    public void applyMatrices(int program, Matrix4f modelView, Matrix4f projection) {
        float[] mvBuf = new float[16];
        float[] projBuf = new float[16];
        modelView.get(mvBuf);
        projection.get(projBuf);
        int mvLoc = GL20.glGetUniformLocation(program, "ModelViewMat");
        int projLoc = GL20.glGetUniformLocation(program, "ProjMat");
        if (mvLoc != -1) GL20.glUniformMatrix4fv(mvLoc, false, mvBuf);
        if (projLoc != -1) GL20.glUniformMatrix4fv(projLoc, false, projBuf);
    }

    public void release() {
        // ShaderRegistry
    }

    private void uniform1f(int program, String name, float value) {
        int loc = GL20.glGetUniformLocation(program, name);
        if (loc != -1) GL20.glUniform1f(loc, value);
    }

    private void uniform2f(int program, String name, float x, float y) {
        int loc = GL20.glGetUniformLocation(program, name);
        if (loc != -1) GL20.glUniform2f(loc, x, y);
    }

    private void uniform3f(int program, String name, float x, float y, float z) {
        int loc = GL20.glGetUniformLocation(program, name);
        if (loc != -1) GL20.glUniform3f(loc, x, y, z);
    }

    private void uniform1i(int program, String name, int value) {
        int loc = GL20.glGetUniformLocation(program, name);
        if (loc != -1) GL20.glUniform1i(loc, value);
    }
}