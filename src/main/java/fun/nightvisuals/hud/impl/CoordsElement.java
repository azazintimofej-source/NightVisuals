package fun.nightvisuals.hud.impl;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.hud.HudElement;
import fun.nightvisuals.hud.HudStyle;
import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.hud.Coords;
import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.render.Render;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;

import static fun.nightvisuals.render.font.UIFont.fontSmall;

@SuppressWarnings("SpellCheckingInspection")
public class CoordsElement implements HudElement {
    private int x = 10, y = 210;
    private float width = 96f;
    private float height = 18f;
    private float appearance = 0f;

    @Override
    public void render(DrawContext context) {
        if (!ConfigFetcher.getBool("coords")) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        Coords module = ModuleManager.getModule(Coords.class);
        if (module == null || !module.isEnabled() || mc.player == null) return;

        appearance = MathHelper.lerp(0.12f, appearance, 1f);
        if (appearance < 0.01f) return;

        if (fontSmall == null) return;

        updateHover();

        String coordsText = "X: " + MathHelper.floor(mc.player.getX())
                + " Y: " + MathHelper.floor(mc.player.getY())
                + " Z: " + MathHelper.floor(mc.player.getZ());

        float valueScale = 0.8f;
        float contentWidth = fontSmall.getWidth(coordsText) * valueScale;
        width = MathHelper.lerp(0.14f, width, contentWidth + 16f);
        height = 18f;

        float s = Coords.size.getScale();
        float hoverScale = getHoverScale(0.03f);
        float hoverLift = getHoverLift(1.5f);
        float finalScale = s * hoverScale;

        int accent = Coords.useClientColor.get() ? ClientColor.getColor() : Coords.color.getColor();
        boolean useClient = Coords.useClientColor.get();
        int bgColor = HudStyle.getPanelColor(accent, useClient);
        int cardColor = HudStyle.getCardColor(accent, useClient);
        int textColor = HudStyle.getTextColor(accent, useClient);

        MatrixStack matrices = context.getMatrices();

        matrices.push();
        matrices.translate(x, y + hoverLift, 0);
        matrices.scale(finalScale, finalScale, 1f);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        HudStyle.drawPanelShell(matrices, width, height, appearance, bgColor, cardColor, accent);

        float valueWidth = fontSmall.getWidth(coordsText) * valueScale;
        float textHeight = fontSmall.getHeight() * valueScale;
        matrices.push();
        matrices.translate((width - valueWidth) * 0.5f, (height - textHeight) * 0.5f - 1.2f, 0f);
        matrices.scale(valueScale, valueScale, 1f);
        fontSmall.draw(context, coordsText, 0f, 0f, Render.reAlpha(textColor, appearance));
        matrices.pop();

        matrices.pop();
    }

    @Override public int getX() { return x; }
    @Override public int getY() { return y; }
    @Override public int getWidth() { return (int) (width * Coords.size.getScale()); }
    @Override public int getHeight() { return (int) (height * Coords.size.getScale()); }
    @Override public void setX(int x) { this.x = x; }
    @Override public void setY(int y) { this.y = y; }
    @Override public String getName() { return "Coords"; }
}
