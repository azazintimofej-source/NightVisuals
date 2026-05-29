package fun.nightvisuals.hud.impl;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.hud.HudElement;
import fun.nightvisuals.hud.HudStyle;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.module.hud.HotKeys;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.render.input.KeyNameHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;

import java.util.List;

import static fun.nightvisuals.render.font.UIFont.fontNormal;
import static fun.nightvisuals.render.font.UIFont.fontSmall;

public class HotKeysElement implements HudElement {
    private int x = 10, y = 42;
    private float animHeight = 28f;
    private float appearance = 0f;
    private final float width = 105;

    @Override
    public void render(DrawContext context) {
        if (!ConfigFetcher.getBool("hotKeys")) return;

        MinecraftClient mc = MinecraftClient.getInstance();

        HotKeys mod = ModuleManager.getModule(HotKeys.class);
        if (mod == null || !mod.isEnabled()) return;

        boolean isEditing = mc.currentScreen instanceof ChatScreen;
        List<Module> activeBinds = ModuleManager.modules.stream()
                .filter(m -> m.getKey() != 0 && m.isEnabled())
                .toList();

        appearance = MathHelper.lerp(0.12f, appearance, (activeBinds.isEmpty() && !isEditing) ? 0f : 1f);
        if (appearance < 0.01f) return;

        float headerHeight = HudStyle.HEADER_HEIGHT;
        float rowHeight = 14f;
        float targetHeight = headerHeight + (activeBinds.size() * rowHeight) + (activeBinds.isEmpty() ? 0 : 4);
        animHeight = MathHelper.lerp(0.14f, animHeight, targetHeight);

        updateHover();

        float s = HotKeys.size.getScale();
        float hoverScale = getHoverScale(0.03f);
        float hoverLift = getHoverLift(1.5f);
        float finalScale = s * hoverScale;

        int accent = HotKeys.useClientColor.get() ? ClientColor.getColor() : HotKeys.color.getColor();
        boolean useClient = HotKeys.useClientColor.get();
        int bgColor = HudStyle.getPanelColor(accent, useClient);
        int cardColor = HudStyle.getCardColor(accent, useClient);
        int textColor = HudStyle.getTextColor(accent, useClient);

        MatrixStack matrices = context.getMatrices();

        matrices.push();
        matrices.translate(x, y + hoverLift, 0);
        matrices.scale(finalScale, finalScale, 1f);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        HudStyle.drawPanelShell(matrices, width, animHeight, appearance, bgColor, cardColor, accent);

        if (fontNormal == null || fontSmall == null) {
            matrices.pop();
            return;
        }

        HudStyle.drawCenteredHeader(matrices, context, "HotKeys", width, appearance, textColor);

        // === Линия под заголовком ===
        float headerLineY = HudStyle.CONTENT_TOP - 1.5f;
        float headerLineInset = 8f;
        Render.roundedRect(matrices, headerLineInset, headerLineY, width - headerLineInset * 2f, 0.6f, 0.3f,
                Render.reAlpha(0xFF888888, appearance * 0.35f));

        float py = headerHeight;
        for (int i = 0; i < activeBinds.size(); i++) {
            Module m = activeBinds.get(i);
            float rowAlpha = MathHelper.clamp((animHeight - py) / rowHeight, 0, 1) * appearance;
            if (rowAlpha > 0.01f) drawHotkeyRow(context, m, py, rowAlpha, accent);
            py += rowHeight;

            // === Линия-разделитель между строками ===
            if (i < activeBinds.size() - 1) {
                float lineAlpha = MathHelper.clamp((animHeight - py) / rowHeight, 0, 1) * appearance;
                Render.roundedRect(matrices, headerLineInset, py - 1f, width - headerLineInset * 2f, 0.5f, 0.25f,
                        Render.reAlpha(0xFF888888, lineAlpha * 0.2f));
            }
        }

        matrices.pop();
    }

    private void drawHotkeyRow(DrawContext context, Module m, float py, float alpha, int accent) {
        MatrixStack matrices = context.getMatrices();
        int textColor = HudStyle.getSubTextColor(accent, HotKeys.useClientColor.get());
        String name = m.getName();
        String key = "[" + KeyNameHelper.getUpperName(m.getKey()) + "]";

        float keyScale = 0.7f;
        float keyW = fontSmall.getWidth(key) * keyScale;
        float maxNameW = width - keyW - 24;
        float nameScale = Math.min(0.7f, maxNameW / fontSmall.getWidth(name));

        matrices.push();
        matrices.translate(10, py + 2, 0);
        matrices.scale(nameScale, nameScale, 1f);
        fontSmall.draw(context, name, 0, 0, Render.reAlpha(textColor, alpha));
        matrices.pop();

        matrices.push();
        matrices.translate(width - keyW - 10, py + 2, 0);
        matrices.scale(keyScale, keyScale, 1f);
        fontSmall.draw(context, key, 0, 0, Render.reAlpha(accent, alpha));
        matrices.pop();
    }

    @Override public int getX() { return x; }
    @Override public int getY() { return y; }
    @Override public void setX(int x) { this.x = x; }
    @Override public void setY(int y) { this.y = y; }
    @Override public String getName() { return "HotKeys"; }
    @Override public int getWidth() { return (int)(width * HotKeys.size.getScale()); }
    @Override public int getHeight() { return (int)(animHeight * HotKeys.size.getScale()); }

}