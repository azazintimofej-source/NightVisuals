package fun.nightvisuals.gui.utils;

import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.render.Render;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import org.joml.Matrix4f;

import java.awt.Color;

public class ColorPickerDrawer {

    public static void drawPicker(MatrixStack matrices, float x, float y, float width, float height, int baseColor) {
        float[] hsb = Color.RGBtoHSB((baseColor >> 16) & 0xFF, (baseColor >> 8) & 0xFF, baseColor & 0xFF, null);
        int pureColor = Color.HSBtoRGB(hsb[0], 1.0f, 1.0f);

        Render.roundedRect(matrices, x - 0.6f, y - 0.6f, width + 1.2f, height + 1.2f, 2.8f, ClientColor.getBorderColor());
        Render.roundedRect(matrices, x, y, width, height, 2, pureColor);

        drawGradient(matrices, x, y, x + width, y + height, 0xFFFFFFFF, 0x00FFFFFF, true);
        drawGradient(matrices, x, y, x + width, y + height, 0x00000000, 0xFF000000, false);

        float cursorX = x + (hsb[1] * width);
        float cursorY = y + ((1.0f - hsb[2]) * height);
        int outer = hsb[2] > 0.75f ? 0xFF1A1A1A : 0xFFFFFFFF;
        int inner = hsb[2] > 0.75f ? 0xFFFFFFFF : 0xFF1A1A1A;
        Render.roundedRect(matrices, cursorX - 3f, cursorY - 3f, 6f, 6f, 1.8f, outer);
        Render.roundedRect(matrices, cursorX - 1.75f, cursorY - 1.75f, 3.5f, 3.5f, 1.2f, inner);
    }

    public static void drawHueSlider(MatrixStack matrices, float x, float y, float width, float height, int currentColor) {
        int quality = 30;
        float step = width / quality;
        for (int i = 0; i < quality; i++) {
            int c1 = Color.HSBtoRGB(i / (float)quality, 1f, 1f);
            int c2 = Color.HSBtoRGB((i + 1) / (float)quality, 1f, 1f);
            drawGradient(matrices, x + (i * step), y, x + ((i + 1) * step), y + height, c1, c2, true);
        }

        float[] hsb = Color.RGBtoHSB((currentColor >> 16) & 0xFF, (currentColor >> 8) & 0xFF, currentColor & 0xFF, null);
        float cursorX = x + (hsb[0] * width);
        float outerSize = height + 4f;
        float innerSize = height - 1f;
        float outerY = y - 2f;
        float innerY = y + 0.5f;

        Render.roundedRect(matrices, cursorX - outerSize / 2f, outerY, outerSize, outerSize, 2.5f, 0xE61A1A1A);
        Render.roundedRect(matrices, cursorX - innerSize / 2f, innerY, innerSize, innerSize, 2f, currentColor | 0xFF000000);
    }

    private static void drawGradient(MatrixStack matrices, float x, float y, float x2, float y2, int color1, int color2, boolean horizontal) {
        float a1 = (color1 >> 24 & 255) / 255.0F;
        float r1 = (color1 >> 16 & 255) / 255.0F;
        float g1 = (color1 >> 8 & 255) / 255.0F;
        float b1 = (color1 & 255) / 255.0F;
        float a2 = (color2 >> 24 & 255) / 255.0F;
        float r2 = (color2 >> 16 & 255) / 255.0F;
        float g2 = (color2 >> 8 & 255) / 255.0F;
        float b2 = (color2 & 255) / 255.0F;

        Matrix4f matrix = matrices.peek().getPositionMatrix();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        BufferBuilder bufferBuilder = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);

        if (horizontal) {
            bufferBuilder.vertex(matrix, x, y, 0).color(r1, g1, b1, a1);
            bufferBuilder.vertex(matrix, x, y2, 0).color(r1, g1, b1, a1);
            bufferBuilder.vertex(matrix, x2, y2, 0).color(r2, g2, b2, a2);
            bufferBuilder.vertex(matrix, x2, y, 0).color(r2, g2, b2, a2);
        } else {
            bufferBuilder.vertex(matrix, x, y, 0).color(r1, g1, b1, a1);
            bufferBuilder.vertex(matrix, x, y2, 0).color(r2, g2, b2, a2);
            bufferBuilder.vertex(matrix, x2, y2, 0).color(r2, g2, b2, a2);
            bufferBuilder.vertex(matrix, x2, y, 0).color(r1, g1, b1, a1);
        }
        BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());

        RenderSystem.disableBlend();
    }
}