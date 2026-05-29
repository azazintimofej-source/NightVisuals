package fun.nightvisuals.gui.utils;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.render.core.RenderContext;
import fun.nightvisuals.render.shader.ShaderRenderer;
import org.lwjgl.opengl.GL11;

public class GuiDimHelper {

    public static void drawDimWithCutout(RenderContext ctx, int screenW, int screenH,
                                         float panelX, float panelY, float panelW, float panelH,
                                         float radius, int dimColor) {
        GL11.glEnable(GL11.GL_STENCIL_TEST);
        GL11.glClear(GL11.GL_STENCIL_BUFFER_BIT);

        GL11.glStencilFunc(GL11.GL_ALWAYS, 1, 0xFF);
        GL11.glStencilOp(GL11.GL_KEEP, GL11.GL_KEEP, GL11.GL_REPLACE);
        GL11.glStencilMask(0xFF);

        GL11.glColorMask(false, false, false, false);

        ShaderRenderer.drawRounded(ctx, panelX, panelY, panelW, panelH, radius, 0xFFFFFFFF);

        GL11.glColorMask(true, true, true, true);
        GL11.glStencilFunc(GL11.GL_NOTEQUAL, 1, 0xFF);
        GL11.glStencilMask(0x00);

        ctx.getDrawContext().fill(0, 0, screenW, screenH, dimColor);

        GL11.glDisable(GL11.GL_STENCIL_TEST);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }
}