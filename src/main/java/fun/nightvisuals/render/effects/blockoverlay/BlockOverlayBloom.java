package fun.nightvisuals.render.effects.blockoverlay;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.render.Zoom;
import fun.nightvisuals.module.visuals.BlockOverlay;
import fun.nightvisuals.mixin.accessors.GameRendererAccessor;
import fun.nightvisuals.render.shader.BlockOverlayShaderRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.*;

import java.nio.FloatBuffer;

public class BlockOverlayBloom {

    private SimpleFramebuffer fboA = null;
    private SimpleFramebuffer fboB = null;
    private int fsQuadVao = 0;
    private int fsQuadVbo = 0;

    private void ensureFBOs(int w, int h) {
        if (fboA == null || fboA.textureWidth != w || fboA.textureHeight != h) {
            if (fboA != null) fboA.delete();
            fboA = new SimpleFramebuffer(w, h, false);
            fboA.setClearColor(0, 0, 0, 0);
        }
        if (fboB == null || fboB.textureWidth != w || fboB.textureHeight != h) {
            if (fboB != null) fboB.delete();
            fboB = new SimpleFramebuffer(w, h, false);
            fboB.setClearColor(0, 0, 0, 0);
        }
    }

    public void bloomBegin() {
        MinecraftClient mc = MinecraftClient.getInstance();
        int w = mc.getWindow().getFramebufferWidth();
        int h = mc.getWindow().getFramebufferHeight();
        ensureFBOs(w, h);
        fboA.clear();
        fboA.beginWrite(true);
        RenderSystem.enableBlend();
    }

    public void bloomEnd(BlockOverlayShaderRenderer shaders, float str, int passes) {
        MinecraftClient mc = MinecraftClient.getInstance();
        float w = mc.getWindow().getFramebufferWidth();
        float h = mc.getWindow().getFramebufferHeight();
        int effectivePasses = Math.max(1, passes);
        float bloomPower = Math.max(0.0f, str);
        float compositeStrength = 0.45f + bloomPower * 0.55f;
        int previousProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        int previousTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        int previousFramebuffer = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        int previousActiveTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);

        try {
            GL13.glActiveTexture(GL13.GL_TEXTURE0);

            for (int pass = 0; pass < effectivePasses; pass++) {
                float rad = 1.35f + pass * 1.1f + (effectivePasses <= 1 ? 0.0f : (float) pass / (float) (effectivePasses - 1)) * 0.85f;

                fboB.clear();
                fboB.beginWrite(true);
                shaders.bindBlurProgram(rad, 0, w, h);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, fboA.getColorAttachment());
                fsQuad();
                GL20.glUseProgram(0);

                fboA.clear();
                fboA.beginWrite(true);
                shaders.bindBlurProgram(0, rad, w, h);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, fboB.getColorAttachment());
                fsQuad();
                GL20.glUseProgram(0);
            }

            com.mojang.blaze3d.platform.GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, previousFramebuffer);
            RenderSystem.viewport(0, 0, (int)w, (int)h);
            RenderSystem.enableBlend();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            shaders.bindCompositeProgram(compositeStrength);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, fboA.getColorAttachment());
            fsQuad();
            GL20.glUseProgram(0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        } finally {
            GL20.glUseProgram(previousProgram);
            GL13.glActiveTexture(previousActiveTexture);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, previousTexture);
            com.mojang.blaze3d.platform.GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, previousFramebuffer);
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.lineWidth(1f);
            RenderSystem.setShaderTexture(0, 0);
        }
    }

    private void fsQuad() {
        int prevVao = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
        int prevVbo = GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING);

        if (fsQuadVao == 0) {
            float[] data = {
                    -1,-1,0, 0,0,   1,-1,0, 1,0,   1,1,0, 1,1,
                    -1,-1,0, 0,0,   1,1,0, 1,1,   -1,1,0, 0,1
            };
            fsQuadVao = GL30.glGenVertexArrays();
            fsQuadVbo = GL15.glGenBuffers();
            GL30.glBindVertexArray(fsQuadVao);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, fsQuadVbo);
            FloatBuffer buf = BufferUtils.createFloatBuffer(data.length);
            buf.put(data).flip();
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, buf, GL15.GL_STATIC_DRAW);
            GL20.glEnableVertexAttribArray(0);
            GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, 20, 0);
            GL20.glEnableVertexAttribArray(1);
            GL20.glVertexAttribPointer(1, 2, GL11.GL_FLOAT, false, 20, 12);
        } else {
            GL30.glBindVertexArray(fsQuadVao);
        }

        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 6);

        GL30.glBindVertexArray(prevVao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, prevVbo);
    }

    public float computeBloomWorldExpansion(VoxelShape shape, BlockPos pos, Vec3d cam, float partialTicks) {
        MinecraftClient mc = MinecraftClient.getInstance();
        final double[] bounds = {
                Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY,
                Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY
        };

        shape.forEachBox((x0, y0, z0, x1, y1, z1) -> {
            bounds[0] = Math.min(bounds[0], x0);
            bounds[1] = Math.min(bounds[1], y0);
            bounds[2] = Math.min(bounds[2], z0);
            bounds[3] = Math.max(bounds[3], x1);
            bounds[4] = Math.max(bounds[4], y1);
            bounds[5] = Math.max(bounds[5], z1);
        });

        if (!Double.isFinite(bounds[0])) return 0.0f;

        double centerX = pos.getX() + (bounds[0] + bounds[3]) * 0.5;
        double centerY = pos.getY() + (bounds[1] + bounds[4]) * 0.5;
        double centerZ = pos.getZ() + (bounds[2] + bounds[5]) * 0.5;
        double distance = Math.max(0.05, cam.distanceTo(new Vec3d(centerX, centerY, centerZ)));
        double fov = Math.max(1.0, ((GameRendererAccessor) mc.gameRenderer).nightVisuals$invokeGetFov(mc.gameRenderer.getCamera(), partialTicks, true));
        fov /= resolveBloomReferenceZoomFactor();
        double framebufferHeight = Math.max(1.0, mc.getWindow().getFramebufferHeight());
        double worldPerPixel = (2.0 * distance * Math.tan(Math.toRadians(fov * 0.5))) / framebufferHeight;
        double desiredBloomPixels = 10.0 + BlockOverlay.bloomStr.getFloat() * 7.0;
        double expansion = worldPerPixel * desiredBloomPixels;
        return (float) Math.max(0.0, Math.min(0.35, expansion));
    }

    private float resolveBloomReferenceZoomFactor() {
        Zoom zoom = ModuleManager.getModule(Zoom.class);
        if (zoom == null || !zoom.isEnabled()) return 1.0f;
        return Math.max(1.0f, zoom.zoomFactor.getValue().floatValue());
    }

    public void release() {
        if (fboA != null) { fboA.delete(); fboA = null; }
        if (fboB != null) { fboB.delete(); fboB = null; }
        if (fsQuadVao != 0) { GL30.glDeleteVertexArrays(fsQuadVao); fsQuadVao = 0; }
        if (fsQuadVbo != 0) { GL15.glDeleteBuffers(fsQuadVbo); fsQuadVbo = 0; }
    }
}
