package fun.nightvisuals.render.font;

import fun.nightvisuals.font.CustomFontRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;

import java.awt.Font;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.Optional;

public class UIFont {

    public static UIFont fontNormal;
    public static UIFont fontSmall;
    public static UIFont fontTitle;
    public static UIFont fontBrand;
    public static UIFont watermarkNormal;
    public static UIFont watermarkSmall;
    public static UIFont watermarkBrand;

    private final CustomFontRenderer font;

    public UIFont(CustomFontRenderer font) {
        this.font = font;
    }

    public static void init() {
        if (fontTitle != null) return;

        System.out.println("[NV-Font] Starting font load via UIFont.init()...");
        try {
            Identifier id = Identifier.of("nightvisuals", "font/inter.ttf");
            Optional<Resource> resource = MinecraftClient.getInstance().getResourceManager().getResource(id);
            if (resource.isEmpty()) throw new RuntimeException("Font resource not found: " + id);

            byte[] fontBytes;
            try (InputStream rawIs = resource.get().getInputStream()) {
                fontBytes = rawIs.readAllBytes();
            }
            System.out.println("[NV-Font] Read " + fontBytes.length + " bytes");

            Font awtFont = Font.createFont(Font.TRUETYPE_FONT, new ByteArrayInputStream(fontBytes));
            System.out.println("[NV-Font] AWT font created: " + awtFont.getFontName());

            fontTitle  = new UIFont(new CustomFontRenderer(awtFont.deriveFont(20f)));
            fontNormal = new UIFont(new CustomFontRenderer(awtFont.deriveFont(16f)));
            fontSmall  = new UIFont(new CustomFontRenderer(awtFont.deriveFont(13f)));
            fontBrand  = new UIFont(new CustomFontRenderer(awtFont.deriveFont(30f)));
            loadWatermarkFont(fontNormal, fontSmall);

            System.out.println("[NV-Font] All fonts loaded successfully!");
        } catch (Exception e) {
            System.err.println("[NV-Font] Exception: " + e.getClass().getSimpleName() + ": " + e.getMessage());
            e.printStackTrace();
            System.out.println("[NV-Font] Falling back to Arial...");

            Font fallback = new Font("Arial", Font.PLAIN, 16);
            fontTitle  = new UIFont(new CustomFontRenderer(fallback.deriveFont(20f)));
            fontNormal = new UIFont(new CustomFontRenderer(fallback.deriveFont(16f)));
            fontSmall  = new UIFont(new CustomFontRenderer(fallback.deriveFont(13f)));
            fontBrand  = new UIFont(new CustomFontRenderer(fallback.deriveFont(30f)));
            watermarkNormal = fontNormal;
            watermarkSmall = fontSmall;
            watermarkBrand = fontSmall;
            System.out.println("[NV-Font] Fallback fonts set");
        }
    }

    private static void loadWatermarkFont(UIFont fallbackNormal, UIFont fallbackSmall) {
        try {
            Identifier id = Identifier.of("nightvisuals", "font/geist-medium.ttf");
            Optional<Resource> resource = MinecraftClient.getInstance().getResourceManager().getResource(id);
            if (resource.isEmpty()) {
                watermarkNormal = fallbackNormal;
                watermarkSmall = fallbackSmall;
                watermarkBrand = fallbackSmall;
                return;
            }

            byte[] fontBytes;
            try (InputStream rawIs = resource.get().getInputStream()) {
                fontBytes = rawIs.readAllBytes();
            }

            Font geist = Font.createFont(Font.TRUETYPE_FONT, new ByteArrayInputStream(fontBytes));
            watermarkNormal = new UIFont(new CustomFontRenderer(geist.deriveFont(15.5f)));
            watermarkSmall = new UIFont(new CustomFontRenderer(geist.deriveFont(12.8f)));
            watermarkBrand = new UIFont(new CustomFontRenderer(geist.deriveFont(Font.BOLD, 13.4f)));
            System.out.println("[NV-Font] Watermark font loaded: " + geist.getFontName());
        } catch (Exception e) {
            watermarkNormal = fallbackNormal;
            watermarkSmall = fallbackSmall;
            watermarkBrand = fallbackSmall;
            System.err.println("[NV-Font] Watermark font fallback: " + e.getMessage());
        }
    }

    public void draw(DrawContext context, String text, float x, float y, int color) {
        font.draw(context, text, x, y, color);
    }

    public void draw(MatrixStack matrices, String text, float x, float y, int color) {
        font.draw(matrices, text, x, y, color);
    }

    public float getScaleToWidth(String text, float maxWidth) {
        float width = getWidth(text);
        if (width <= maxWidth) return 1.0f;
        return maxWidth / width;
    }

    public float getWidth(String text) { return font.getWidth(text); }
    public float getHeight() { return font.getHeight(); }
}
