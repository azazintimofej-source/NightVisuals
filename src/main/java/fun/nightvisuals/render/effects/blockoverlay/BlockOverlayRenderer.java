package fun.nightvisuals.render.effects.blockoverlay;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.module.visuals.BlockOverlay;
import fun.nightvisuals.render.shader.BlockOverlayShaderRenderer;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.awt.Color;

import static fun.nightvisuals.render.effects.blockoverlay.BlockOverlayUtils.*;

public class BlockOverlayRenderer {

    private final BlockOverlayShaderRenderer shaders = new BlockOverlayShaderRenderer();
    private final BlockOverlayState state = new BlockOverlayState();
    private final BlockOverlayBloom bloom = new BlockOverlayBloom();
    private final BlockOverlayModes modes = new BlockOverlayModes();

    public void render(MatrixStack matrices, Vec3d cameraPos, float partialTicks, boolean isFirstPerson) {
        try {
            renderInternal(matrices, cameraPos, partialTicks, isFirstPerson);
        } catch (Exception e) {
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.lineWidth(1f);
            GL20.glUseProgram(0);
            RenderSystem.setShaderTexture(0, 0);
            System.err.println("[BlockOverlay] Render error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void renderInternal(MatrixStack matrices, Vec3d cameraPos, float partialTicks, boolean isFirstPerson) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || mc.crosshairTarget == null) return;
        if (mc.currentScreen != null) return;
        if (mc.crosshairTarget.getType() != HitResult.Type.BLOCK) return;

        int savedProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        int savedVao = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
        int savedVbo = GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING);
        int savedTex = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        int savedFbo = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);

        try {
            BlockHitResult hit = (BlockHitResult) mc.crosshairTarget;
            BlockPos pos = hit.getBlockPos();
            BlockState blockState = mc.world.getBlockState(pos);
            if (blockState.isAir()) return;

            VoxelShape shape = blockState.getOutlineShape(mc.world, pos);
            if (shape.isEmpty()) return;

            shaders.ensureInitialized();

            long now = System.currentTimeMillis();
            boolean targetChanged = (state.prevTarget == null || !state.prevTarget.equals(pos));
            if (targetChanged) {
                state.prevTarget = pos;
                state.targetSwitch = now;
                state.fadeAlpha = 0f;
            }
            if (BlockOverlay.animation.get()) {
                state.fadeAlpha = easeInOut(Math.min((now - state.targetSwitch) / 200f, 1f));
            } else {
                state.fadeAlpha = 1.0f;
            }

            Vec3d cam = cameraPos != null ? cameraPos : mc.gameRenderer.getCamera().getPos();
            float ex = BlockOverlay.expandVal.getFloat();
            float time = state.getTime();
            state.shaderOffsetX = (float)(pos.getX() - cam.x);
            state.shaderOffsetY = (float)(pos.getY() - cam.y);
            state.shaderOffsetZ = (float)(pos.getZ() - cam.z);

            Color c1 = getActiveColor1();
            Color c2 = getActiveColor2();

            String mode = getNormalizedMode();
            float inten = MathHelper.clamp(BlockOverlay.intensityVal.getFloat() * 0.5f, 0.05f, 1.0f) * state.fadeAlpha;
            if ((mode.equalsIgnoreCase("Galaxy") || mode.equalsIgnoreCase("Stars") ||
                 mode.equalsIgnoreCase("Plasma") || mode.equalsIgnoreCase("Waves")) && inten < 0.25f) {
                inten = Math.max(inten, 0.25f);
            }

            float fill = BlockOverlay.fillStr.getFloat();
            float outline = BlockOverlay.outlineStr.getFloat();
            float scale = getActiveScale();
            boolean tooCloseForFill = isFirstPerson && isCameraTooCloseToShape(shape, pos, cam, ex);
            float safeFill = tooCloseForFill ? 0.0f : fill;
            float bloomExpand = bloom.computeBloomWorldExpansion(shape, pos, cam, partialTicks);

            int prog = shaders.getProgramForMode(mode);
            boolean useBloom = BlockOverlay.bloom.get() && shaders.isBloomReady() && !tooCloseForFill;

            if (useBloom) {
                bloom.bloomBegin();
                renderOverlayPass(matrices, shape, cam, pos, ex, mode, time, c1, c2, inten, safeFill, outline, scale, prog, true, bloomExpand);
                com.mojang.blaze3d.platform.GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, savedFbo);
                RenderSystem.viewport(0, 0, mc.getWindow().getFramebufferWidth(), mc.getWindow().getFramebufferHeight());
                bloom.bloomEnd(shaders, BlockOverlay.bloomStr.getFloat(), (int) BlockOverlay.bloomPass.getFloat());
            }

            if (tooCloseForFill) {
                renderOutlineOnlyPass(matrices, shape, cam, pos, ex, time, c1, c2, inten, outline);
            } else {
                renderOverlayPass(matrices, shape, cam, pos, ex, mode, time, c1, c2, inten, safeFill, outline, scale, prog, false, 0.0f);
            }
        } finally {
            GL20.glUseProgram(savedProgram);
            GL30.glBindVertexArray(savedVao);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, savedVbo);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, savedTex);
            com.mojang.blaze3d.platform.GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, savedFbo);
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.lineWidth(1f);
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        }
    }

    private void renderOutlineOnlyPass(MatrixStack matrices, VoxelShape shape, Vec3d cam, BlockPos pos, float ex, float time, Color c1, Color c2, float inten, float outline) {
        if (outline <= 0.01f) return;
        boolean matrixPushed = false;

        try {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableCull();
            RenderSystem.depthMask(false);
            RenderSystem.disableDepthTest();

            matrices.push();
            matrixPushed = true;
            matrices.translate(-cam.x + pos.getX(), -cam.y + pos.getY(), -cam.z + pos.getZ());

            Tessellator tess = Tessellator.getInstance();
            Matrix4f mat = matrices.peek().getPositionMatrix();

            float r1 = c1.getRed()/255f, g1 = c1.getGreen()/255f, b1 = c1.getBlue()/255f;
            float r2 = c2.getRed()/255f, g2 = c2.getGreen()/255f, b2 = c2.getBlue()/255f;
            float mix = outlineColorMix(time);
            float blink = outlineBlinkMul(time);
            float cr = r1+(r2-r1)*mix, cg = g1+(g2-g1)*mix, cb = b1+(b2-b1)*mix;

            shape.forEachBox((x0, y0, z0, x1, y1, z1) -> {
                float fx0=(float)(x0-ex), fy0=(float)(y0-ex), fz0=(float)(z0-ex);
                float fx1=(float)(x1+ex), fy1=(float)(y1+ex), fz1=(float)(z1+ex);
                drawGlowEdges(tess, mat, fx0, fy0, fz0, fx1, fy1, fz1, cr, cg, cb, outline*inten*blink, BlockOverlay.lineW.getFloat(), 2);
            });
            RenderSystem.defaultBlendFunc();
        } finally {
            if (matrixPushed) matrices.pop();
            GL20.glUseProgram(0);
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.lineWidth(1f);
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        }
    }

    private void renderOverlayPass(MatrixStack matrices, VoxelShape shape, Vec3d cam, BlockPos pos, float ex, String mode, float time, Color c1, Color c2, float inten, float fill, float outline, float scale, int prog, boolean bloomSource, float bloomExpand) {
        float passFill = bloomSource ? Math.min(1.05f, fill * 0.95f + 0.12f) : fill;
        float passOutline = bloomSource ? Math.min(0.55f, outline * 0.35f) : outline;
        float passIntensity = bloomSource ? inten * 1.35f : inten;
        boolean matrixPushed = false;

        try {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableCull();
            RenderSystem.depthMask(false);
            RenderSystem.disableDepthTest();

            matrices.push();
            matrixPushed = true;
            matrices.translate(-cam.x + pos.getX(), -cam.y + pos.getY(), -cam.z + pos.getZ());

            Tessellator tess = Tessellator.getInstance();
            Matrix4f mat = matrices.peek().getPositionMatrix();
            float offX = state.shaderOffsetX, offY = state.shaderOffsetY, offZ = state.shaderOffsetZ;

            shape.forEachBox((x0, y0, z0, x1, y1, z1) -> {
                float effectiveExpand = ex + (bloomSource ? bloomExpand : 0.0f);
                float fx0=(float)(x0-effectiveExpand), fy0=(float)(y0-effectiveExpand), fz0=(float)(z0-effectiveExpand);
                float fx1=(float)(x1+effectiveExpand), fy1=(float)(y1+effectiveExpand), fz1=(float)(z1+effectiveExpand);

                switch (mode) {
                    case "Plasma"   -> modes.renderPlasma(tess, mat, fx0, fy0, fz0, fx1, fy1, fz1, time, c1, c2, passIntensity, passFill, passOutline, scale, prog, shaders, offX, offY, offZ);
                    case "Plasma 2" -> modes.renderPlasma2(tess, mat, fx0, fy0, fz0, fx1, fy1, fz1, time, c1, c2, passIntensity, passFill, passOutline, scale, prog, shaders, offX, offY, offZ);
                    case "Pulse"    -> modes.renderPulse(tess, mat, fx0, fy0, fz0, fx1, fy1, fz1, time, c1, c2, passIntensity, passFill, passOutline, scale, prog, shaders, offX, offY, offZ);
                    case "Neon"     -> modes.renderNeon(tess, mat, fx0, fy0, fz0, fx1, fy1, fz1, time, c1, c2, passIntensity, passFill, passOutline, scale, prog, shaders, offX, offY, offZ);
                    case "Galaxy"   -> modes.renderGalaxy(tess, mat, fx0, fy0, fz0, fx1, fy1, fz1, time, c1, c2, passIntensity, passFill, passOutline, scale, prog, shaders, offX, offY, offZ);
                    case "Waves"    -> modes.renderWaves(tess, mat, fx0, fy0, fz0, fx1, fy1, fz1, time, c1, c2, passIntensity, passFill, passOutline, scale, prog, shaders, offX, offY, offZ);
                    case "Stars"    -> modes.renderStars(tess, mat, fx0, fy0, fz0, fx1, fy1, fz1, time, c1, c2, passIntensity, passFill, passOutline, scale, prog, shaders, offX, offY, offZ);
                }
            });
        } finally {
            if (matrixPushed) matrices.pop();
            GL30.glBindVertexArray(0);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
            GL20.glUseProgram(0);
            RenderSystem.setShaderTexture(0, 0);
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            RenderSystem.lineWidth(1f);
        }
    }

    public void release() {
        shaders.release();
        bloom.release();
        modes.release();
        state.reset();
    }
}
