package fun.nightvisuals.render.shader;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.render.color.ColorUtils;
import fun.nightvisuals.render.core.RenderContext;
import net.minecraft.client.MinecraftClient;
import org.joml.Matrix4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.FloatBuffer;
import java.util.concurrent.atomic.AtomicBoolean;

public final class ShaderRenderer {

    private ShaderRenderer() {}

    private static final AtomicBoolean LOGGED_ROUNDED_FALLBACK = new AtomicBoolean();
    private static final AtomicBoolean LOGGED_GLOW_FALLBACK    = new AtomicBoolean();

    private static boolean prevBlend;
    private static boolean prevDepthTest;
    private static boolean prevCullFace;

    private static int quadVao = 0;
    private static int quadVbo = 0;
    private static FloatBuffer quadBuffer;

    private static void ensureQuad() {
        if (quadVao != 0) return;
        quadVao = GL30.glGenVertexArrays();
        quadVbo = GL15.glGenBuffers();
        GL30.glBindVertexArray(quadVao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, quadVbo);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, 6 * 5 * 4L, GL15.GL_DYNAMIC_DRAW);
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, 20, 0);
        GL20.glEnableVertexAttribArray(1);
        GL20.glVertexAttribPointer(1, 2, GL11.GL_FLOAT, false, 20, 12);
        GL30.glBindVertexArray(0);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        quadBuffer = BufferUtils.createFloatBuffer(30);
    }

    private static void drawQuad(float[] data) {
        ensureQuad();

        int prevVao = GL30.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
        int prevVbo = GL15.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING);

        GL30.glBindVertexArray(quadVao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, quadVbo);
        quadBuffer.clear();
        quadBuffer.put(data).flip();
        GL15.glBufferSubData(GL15.GL_ARRAY_BUFFER, 0, quadBuffer);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 6);

        GL30.glBindVertexArray(prevVao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, prevVbo);
    }

    private static ShaderLoader getRounded() {
        return ShaderRegistry.get("rect");
    }

    private static ShaderLoader getGlow() {
        return ShaderRegistry.get("glow");
    }


    public static void drawFull(RenderContext ctx,
                                float x, float y, float w, float h,
                                float radius,
                                int color1, int color2,
                                float blur,
                                float borderWidth, int borderColor,
                                float innerShadowSize, int innerShadowColor) {
        if (w <= 0 || h <= 0) return;
        if (isTransparent(color1) && isTransparent(color2)) return;

        if (ctx.getDrawContext() != null) {
            ctx.getDrawContext().draw();
        }

        setupBlend();

        ShaderLoader shader = getRounded();
        if (!shader.isValid()) {
            if (LOGGED_ROUNDED_FALLBACK.compareAndSet(false, true)) {
                System.err.println("[NightVisuals] ShaderRenderer: rounded program invalid — fallback.");
            }
            fallbackVerticalGradient(ctx, x, y, w, h, color1, color2);
            teardownBlend();
            return;
        }

        int prevProg = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);

        shader.bind();
        Matrix4f projection = new Matrix4f().ortho(0,
                MinecraftClient.getInstance().getWindow().getScaledWidth(),
                MinecraftClient.getInstance().getWindow().getScaledHeight(), 0,
                -10000, 10000);
        shader.setMatrix4("ProjMat", projection);
        shader.setMatrix4("ModelViewMat", ctx.getMatrix());
        shader.setUniform("rectSize",         w, h);
        shader.setUniform("radius",           clampRadius(radius, w, h));
        shader.setUniform("color1",           channelsF(color1));
        shader.setUniform("color2",           channelsF(color2));
        shader.setUniform("gradientMode",     0f);
        shader.setUniform("blur",             blur);
        shader.setUniform("borderWidth",      borderWidth);
        shader.setUniform("borderColor",      channelsF(borderColor));
        shader.setUniform("innerShadowSize",  innerShadowSize);
        shader.setUniform("innerShadowColor", channelsF(innerShadowColor));
        shader.setUniform("useTexture", 0f);
        shader.setUniform("texAlpha",   1f);
        shader.setUniform("texSampler", 0);
        shader.setUniform("useRadius4", 0f);
        shader.setUniform("radius4",    0f, 0f, 0f, 0f);
        shader.setUniform("invertMask", 0f);

        drawQuad(new float[]{
                x,     y,     0, 0f, 0f,
                x + w, y,     0, 1f, 0f,
                x + w, y + h, 0, 1f, 1f,
                x,     y,     0, 0f, 0f,
                x + w, y + h, 0, 1f, 1f,
                x,     y + h, 0, 0f, 1f
        });

        GL20.glUseProgram(prevProg);
        teardownBlend();
    }

    public static void drawFullCornerGradient(RenderContext ctx,
                                              float x, float y, float w, float h,
                                              float radius,
                                              int colorTL, int colorTR,
                                              int colorBL, int colorBR) {
        if (w <= 0 || h <= 0) return;

        if (ctx.getDrawContext() != null) {
            ctx.getDrawContext().draw();
        }

        setupBlend();

        ShaderLoader shader = getRounded();
        if (!shader.isValid()) {
            if (LOGGED_ROUNDED_FALLBACK.compareAndSet(false, true)) {
                System.err.println("[NightVisuals] ShaderRenderer: rounded program invalid — fallback.");
            }
            int mixTop = ColorUtils.lerp(colorTL, colorTR, 0.5f);
            int mixBot = ColorUtils.lerp(colorBL, colorBR, 0.5f);
            fallbackVerticalGradient(ctx, x, y, w, h, mixTop, mixBot);
            teardownBlend();
            return;
        }

        int prevProg = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);

        shader.bind();
        Matrix4f projection = new Matrix4f().ortho(0,
                MinecraftClient.getInstance().getWindow().getScaledWidth(),
                MinecraftClient.getInstance().getWindow().getScaledHeight(), 0,
                -10000, 10000);
        shader.setMatrix4("ProjMat", projection);
        shader.setMatrix4("ModelViewMat", ctx.getMatrix());
        shader.setUniform("rectSize",     w, h);
        shader.setUniform("radius",       clampRadius(radius, w, h));
        shader.setUniform("gradientMode", 1f);
        shader.setUniform("colorTL",      channelsF(colorTL));
        shader.setUniform("colorTR",      channelsF(colorTR));
        shader.setUniform("colorBL",      channelsF(colorBL));
        shader.setUniform("colorBR",      channelsF(colorBR));
        shader.setUniform("color1",           0f, 0f, 0f, 0f);
        shader.setUniform("color2",           0f, 0f, 0f, 0f);
        shader.setUniform("blur",             0f);
        shader.setUniform("borderWidth",      0f);
        shader.setUniform("borderColor",      0f, 0f, 0f, 0f);
        shader.setUniform("innerShadowSize",  0f);
        shader.setUniform("innerShadowColor", 0f, 0f, 0f, 0f);
        shader.setUniform("useTexture", 0f);
        shader.setUniform("texAlpha",   1f);
        shader.setUniform("texSampler", 0);
        shader.setUniform("useRadius4", 0f);
        shader.setUniform("radius4",    0f, 0f, 0f, 0f);
        shader.setUniform("invertMask", 0f);

        drawQuad(new float[]{
                x,     y,     0, 0f, 0f,
                x + w, y,     0, 1f, 0f,
                x + w, y + h, 0, 1f, 1f,
                x,     y,     0, 0f, 0f,
                x + w, y + h, 0, 1f, 1f,
                x,     y + h, 0, 0f, 1f
        });

        GL20.glUseProgram(prevProg);
        teardownBlend();
    }

    public static void drawRoundedInverted(RenderContext ctx,
                                           float panelX, float panelY, float panelW, float panelH,
                                           float radius, int color) {
        if (panelW <= 0 || panelH <= 0) return;

        if (ctx.getDrawContext() != null) {
            ctx.getDrawContext().draw();
        }

        setupBlend();

        ShaderLoader shader = getRounded();
        if (!shader.isValid()) {
            teardownBlend();
            return;
        }

        float screenW = MinecraftClient.getInstance().getWindow().getScaledWidth();
        float screenH = MinecraftClient.getInstance().getWindow().getScaledHeight();

        int prevProg = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);

        shader.bind();
        Matrix4f projection = new Matrix4f().ortho(0,
                MinecraftClient.getInstance().getWindow().getScaledWidth(),
                MinecraftClient.getInstance().getWindow().getScaledHeight(), 0,
                -10000, 10000);
        shader.setMatrix4("ProjMat", projection);
        shader.setMatrix4("ModelViewMat", ctx.getMatrix());
        shader.setUniform("rectSize",         panelW, panelH);
        shader.setUniform("radius",           clampRadius(radius, panelW, panelH));
        shader.setUniform("color1",           channelsF(color));
        shader.setUniform("color2",           channelsF(color));
        shader.setUniform("gradientMode",     0f);
        shader.setUniform("blur",             0f);
        shader.setUniform("borderWidth",      0f);
        shader.setUniform("borderColor",      0f, 0f, 0f, 0f);
        shader.setUniform("innerShadowSize",  0f);
        shader.setUniform("innerShadowColor", 0f, 0f, 0f, 0f);
        shader.setUniform("useTexture",       0f);
        shader.setUniform("texAlpha",         1f);
        shader.setUniform("texSampler",       0);
        shader.setUniform("useRadius4",       0f);
        shader.setUniform("radius4",          0f, 0f, 0f, 0f);
        shader.setUniform("invertMask",       1f);

        float u0 = (0 - panelX) / panelW;
        float v0 = (0 - panelY) / panelH;
        float u1 = (screenW - panelX) / panelW;
        float v1 = (screenH - panelY) / panelH;

        drawQuad(new float[]{
                0,       0,       0, u0, v0,
                screenW, 0,       0, u1, v0,
                screenW, screenH, 0, u1, v1,
                0,       0,       0, u0, v0,
                screenW, screenH, 0, u1, v1,
                0,       screenH, 0, u0, v1
        });

        GL20.glUseProgram(prevProg);
        teardownBlend();
    }

    public static void drawGlow(RenderContext ctx,
                                float x, float y, float w, float h,
                                float radius, int glowColor,
                                float glowSize, float intensity) {

        if (ctx.getDrawContext() != null) {
            ctx.getDrawContext().draw();
        }

        setupBlend();

        ShaderLoader shader = getGlow();
        if (!shader.isValid()) {
            if (LOGGED_GLOW_FALLBACK.compareAndSet(false, true)) {
                System.err.println("[NightVisuals] ShaderRenderer: glow program invalid — fallback.");
            }
            int a = (glowColor >> 24) & 0xFF;
            int soft = (Math.min(72, a) << 24) | (glowColor & 0x00FFFFFF);
            if (ctx.getDrawContext() != null) {
                ctx.getDrawContext().fill(
                        (int)(x - glowSize), (int)(y - glowSize),
                        (int)(x + w + glowSize), (int)(y + h + glowSize), soft);
            }
            teardownBlend();
            return;
        }

        float gx = x - glowSize;
        float gy = y - glowSize;
        float gw = w + glowSize * 2f;
        float gh = h + glowSize * 2f;

        int prevProg = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);

        shader.bind();
        Matrix4f projection = new Matrix4f().ortho(0,
                MinecraftClient.getInstance().getWindow().getScaledWidth(),
                MinecraftClient.getInstance().getWindow().getScaledHeight(), 0,
                -10000, 10000);
        shader.setMatrix4("ProjMat", projection);
        shader.setMatrix4("ModelViewMat", ctx.getMatrix());
        shader.setUniform("rectSize",    gw, gh);
        shader.setUniform("innerSize",   w, h);
        shader.setUniform("radius",      clampRadius(radius + glowSize, gw, gh));
        shader.setUniform("innerRadius", clampRadius(radius, w, h));
        shader.setUniform("color",       channelsF(glowColor));
        shader.setUniform("intensity",   intensity);

        drawQuad(new float[]{
                gx,      gy,      0, 0f, 0f,
                gx + gw, gy,      0, 1f, 0f,
                gx + gw, gy + gh, 0, 1f, 1f,
                gx,      gy,      0, 0f, 0f,
                gx + gw, gy + gh, 0, 1f, 1f,
                gx,      gy + gh, 0, 0f, 1f
        });

        GL20.glUseProgram(prevProg);
        teardownBlend();
    }

    public static void drawRounded(RenderContext ctx, float x, float y, float w, float h,
                                   float radius, int color) {
        drawFull(ctx, x, y, w, h, radius, color, color, 0f, 0f, 0, 0f, 0);
    }

    public static void drawRoundedGradient(RenderContext ctx, float x, float y, float w, float h,
                                           float radius, int color1, int color2, float blur) {
        drawFull(ctx, x, y, w, h, radius, color1, color2, blur, 0f, 0, 0f, 0);
    }

    public static void drawRoundedWithBorder(RenderContext ctx, float x, float y, float w, float h,
                                             float radius, int bgColor,
                                             float borderWidth, int borderColor) {
        drawFull(ctx, x, y, w, h, radius, bgColor, bgColor, 0f, borderWidth, borderColor, 0f, 0);
    }

    public static void drawRoundedHorizontalGradient(RenderContext ctx,
                                                     float x, float y, float w, float h,
                                                     float radius,
                                                     int colorLeft, int colorRight) {
        drawFullCornerGradient(ctx, x, y, w, h, radius, colorLeft, colorRight, colorLeft, colorRight);
    }

    public static void drawRoundedCornerGradient(RenderContext ctx,
                                                 float x, float y, float w, float h,
                                                 float radius,
                                                 int colorTL, int colorTR,
                                                 int colorBL, int colorBR) {
        drawFullCornerGradient(ctx, x, y, w, h, radius, colorTL, colorTR, colorBL, colorBR);
    }

    private static void setupBlend() {
        prevBlend = GL11.glIsEnabled(GL11.GL_BLEND);
        prevDepthTest = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        prevCullFace = GL11.glIsEnabled(GL11.GL_CULL_FACE);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        GL11.glDisable(GL11.GL_CULL_FACE);
    }

    private static void teardownBlend() {
        if (prevCullFace) GL11.glEnable(GL11.GL_CULL_FACE);
        else GL11.glDisable(GL11.GL_CULL_FACE);

        if (prevDepthTest) RenderSystem.enableDepthTest();
        else RenderSystem.disableDepthTest();

        if (prevBlend) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
        } else {
            RenderSystem.disableBlend();
        }

        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    private static float clampRadius(float r, float w, float h) {
        return Math.min(r, Math.min(w, h) * 0.5f);
    }

    private static boolean isTransparent(int color) {
        return ((color >> 24) & 0xFF) < 2;
    }

    private static float[] channelsF(int color) {
        return new float[]{
                ((color >> 16) & 0xFF) / 255f,
                ((color >>  8) & 0xFF) / 255f,
                ( color        & 0xFF) / 255f,
                ((color >> 24) & 0xFF) / 255f
        };
    }

    private static void fallbackVerticalGradient(RenderContext ctx,
                                                 float x, float y, float w, float h,
                                                 int top, int bottom) {
        if (ctx.getDrawContext() == null) return;
        int ix = Math.round(x);
        int iy = Math.round(y);
        int iw = Math.max(1, Math.round(w));
        int ih = Math.max(1, Math.round(h));
        int h2 = Math.max(1, ih / 2);
        ctx.getDrawContext().fill(ix, iy,      ix + iw, iy + h2, top);
        ctx.getDrawContext().fill(ix, iy + h2, ix + iw, iy + ih, bottom);
    }
}