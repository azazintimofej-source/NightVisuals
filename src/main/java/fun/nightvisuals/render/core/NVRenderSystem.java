package fun.nightvisuals.render.core;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gl.ShaderProgramKeys;
import org.lwjgl.opengl.GL11;

public final class NVRenderSystem {

    private NVRenderSystem() {}

    private static boolean blendActive = false;
    private static boolean cullActive = true;
    private static boolean depthTestActive = true;
    private static boolean depthMaskActive = true;

    public enum BlendMode {
        NORMAL,
        ADDITIVE,
        MULTIPLY,
        PREMULTIPLIED
    }

    public static final class RenderState {
        private final boolean blend;
        private final boolean cull;
        private final boolean depthTest;
        private final boolean depthMask;

        private RenderState() {
            this.blend = blendActive;
            this.cull = cullActive;
            this.depthTest = depthTestActive;
            this.depthMask = depthMaskActive;
        }

        public void restore() {
            setBlend(blend);
            setCull(cull);
            setDepthTest(depthTest);
            setDepthMask(depthMask);
        }
    }

    public static RenderState saveState() {
        return new RenderState();
    }

    public static void setBlend(boolean enabled) {
        if (blendActive == enabled) return;
        blendActive = enabled;
        if (enabled) RenderSystem.enableBlend();
        else RenderSystem.disableBlend();
    }

    public static void setCull(boolean enabled) {
        if (cullActive == enabled) return;
        cullActive = enabled;
        if (enabled) RenderSystem.enableCull();
        else RenderSystem.disableCull();
    }

    public static void setDepthTest(boolean enabled) {
        if (depthTestActive == enabled) return;
        depthTestActive = enabled;
        if (enabled) RenderSystem.enableDepthTest();
        else RenderSystem.disableDepthTest();
    }

    public static void setDepthMask(boolean enabled) {
        if (depthMaskActive == enabled) return;
        depthMaskActive = enabled;
        RenderSystem.depthMask(enabled);
    }

    public static void setBlendMode(BlendMode mode) {
        setBlend(true);
        switch (mode) {
            case NORMAL ->
                    RenderSystem.blendFuncSeparate(
                            GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA,
                            GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
            case ADDITIVE ->
                    RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            case MULTIPLY ->
                    RenderSystem.blendFunc(GL11.GL_DST_COLOR, GL11.GL_ZERO);
            case PREMULTIPLIED ->
                    RenderSystem.blendFunc(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        }
    }

    public static void begin3D(BlendMode blendMode) {
        setBlend(true);
        setBlendMode(blendMode);
        setCull(false);
        setDepthTest(true);
        setDepthMask(false);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
    }

    public static void begin3DGhost(BlendMode blendMode) {
        setBlend(true);
        setBlendMode(blendMode);
        setCull(false);
        setDepthTest(false);
        setDepthMask(false);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
    }

    public static void beginLines(float width, boolean smooth) {
        setBlend(true);
        setBlendMode(BlendMode.NORMAL);
        setCull(false);
        setDepthTest(true);
        setDepthMask(false);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
        RenderSystem.lineWidth(width);
        if (smooth) {
            GL11.glEnable(GL11.GL_LINE_SMOOTH);
            GL11.glHint(GL11.GL_LINE_SMOOTH_HINT, GL11.GL_NICEST);
        }
    }

    public static void end() {
        setBlend(false);
        setCull(true);
        setDepthTest(true);
        setDepthMask(true);
        RenderSystem.lineWidth(1.0f);
        GL11.glDisable(GL11.GL_LINE_SMOOTH);
        RenderSystem.defaultBlendFunc();
    }
}