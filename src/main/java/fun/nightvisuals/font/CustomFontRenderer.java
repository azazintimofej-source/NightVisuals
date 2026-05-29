package fun.nightvisuals.font;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.*;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

public class CustomFontRenderer {
    private static final float FONT_Z_LAYER = 900.0f;
    private final Map<Character, CharData> charMap = new HashMap<>();
    private Identifier textureId;
    private final int textureWidth = 2048;
    private final int textureHeight = 2048;
    private final float fontSize;

    public CustomFontRenderer(Font font) {
        this.fontSize = font.getSize2D();
        setupAtlas(font);
    }

    private void setupAtlas(Font font) {
        Font bigFont = font.deriveFont(font.getSize2D() * 2.0f);
        BufferedImage img = new BufferedImage(textureWidth, textureHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();

        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setFont(bigFont);

        FontMetrics fm = g.getFontMetrics();
        int x = 4, y = 4;

        for (int i = 0; i < 1200; i++) {
            char c = (char) i;
            if (bigFont.canDisplay(c)) {
                int cw = fm.charWidth(c);
                if (cw <= 0) cw = 7;

                if (x + cw + 8 > textureWidth) {
                    x = 4;
                    y += fm.getHeight() + 12;
                }

                g.setColor(Color.WHITE);
                g.drawString(String.valueOf(c), x, y + fm.getAscent());

                charMap.put(c, new CharData(x, y, cw, fm.getHeight()));
                x += cw + 12;
            }
        }
        g.dispose();

        NativeImage nativeImage = new NativeImage(textureWidth, textureHeight, true);
        for (int j = 0; j < textureHeight; j++) {
            for (int k = 0; k < textureWidth; k++) {
                int argb = img.getRGB(k, j);
                nativeImage.setColorArgb(k, j, argb);
            }
        }
        Identifier id = Identifier.of("nightvisuals", "nv_font_" + (int)fontSize + "_" + System.nanoTime());
        NativeImageBackedTexture tex = new NativeImageBackedTexture(nativeImage);
        MinecraftClient.getInstance().getTextureManager().registerTexture(id, tex);
        this.textureId = id;
    }

    public void draw(DrawContext ctx, String text, float x, float y, int color) {
        if (text == null || text.isEmpty()) return;

        ctx.draw();
        draw(ctx.getMatrices(), text, x, y, color);
    }

    public void draw(MatrixStack ms, String text, float x, float y, int color) {
        if (text == null || text.isEmpty()) return;

        ms.push();
        ms.translate(x, y, FONT_Z_LAYER);
        ms.scale(0.5f, 0.5f, 1f);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderTexture(0, textureId);
        //noinspection resource
        RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);

        float r = (color >> 16 & 255) / 255f;
        float g = (color >> 8 & 255) / 255f;
        float b = (color & 255) / 255f;
        float a = (color >> 24 & 255) / 255f;
        if (a == 0f) a = 1f;

        Matrix4f matrix = ms.peek().getPositionMatrix();

        BufferBuilder buf = Tessellator.getInstance()
                .begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);

        float currentX = 0;
        for (char c : text.toCharArray()) {
            CharData d = charMap.getOrDefault(c, charMap.get('?'));
            if (d != null) {
                float u1 = (float) d.x / textureWidth;
                float v1 = (float) d.y / textureHeight;
                float u2 = (float) (d.x + d.width) / textureWidth;
                float v2 = (float) (d.y + d.height) / textureHeight;
                float w = (float) d.width;
                float h = (float) d.height;

                buf.vertex(matrix, currentX, 0, 0).texture(u1, v1).color(r, g, b, a);
                buf.vertex(matrix, currentX, h, 0).texture(u1, v2).color(r, g, b, a);
                buf.vertex(matrix, currentX + w, h, 0).texture(u2, v2).color(r, g, b, a);
                buf.vertex(matrix, currentX + w, 0, 0).texture(u2, v1).color(r, g, b, a);

                currentX += d.width - 1.0f;
            }
        }

        BufferRenderer.drawWithGlobalProgram(buf.end());

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        ms.pop();
    }

    public float getWidth(String text) {
        if (text == null) return 0;
        float w = 0;
        for (char c : text.toCharArray()) {
            CharData d = charMap.getOrDefault(c, charMap.get('?'));
            if (d != null) w += (d.width - 1.0f) * 0.5f;
        }
        return w;
    }

    private static class CharData {
        int x, y, width, height;
        CharData(int x, int y, int width, int height) { this.x = x; this.y = y; this.width = width; this.height = height; }
    }

    public float getHeight() {
        return fontSize;
    }
}
