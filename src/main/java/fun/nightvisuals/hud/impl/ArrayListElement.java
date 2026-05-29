package fun.nightvisuals.hud.impl;

import fun.nightvisuals.hud.HudElement;
import fun.nightvisuals.hud.HudStyle;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.hud.ArrayListHUD;
import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.render.Render;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static fun.nightvisuals.render.font.UIFont.fontSmall;

public class ArrayListElement implements HudElement {
    private static final float ROW_HEIGHT = 12.5f;
    private static final float TEXT_SCALE = 0.67f;
    private static final float SUFFIX_SCALE = 0.61f;
    private static final int SCREEN_MARGIN = 8;
    private static final float NAME_TEXT_OFFSET_Y = 0.35f;
    private static final float SUFFIX_TEXT_OFFSET_Y = 0.95f;

    private final Map<String, Float> moduleAnimations = new HashMap<>();

    private int x = 0, y = 28;
    private boolean initialPositioned;
    private float width = 90f;
    private float height = ROW_HEIGHT;
    private float appearance;

    @Override
    public void render(DrawContext context) {
        if (fontSmall == null) return;
        if (ConfigFetcher.isLoaded() && ConfigFetcher.getConfig() != null
                && ConfigFetcher.getConfig().has("arrayList")
                && !ConfigFetcher.getBool("arrayList")) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        ArrayListHUD arrayListModule = ModuleManager.getModule(ArrayListHUD.class);
        if (arrayListModule == null) return;

        boolean editing = mc.currentScreen instanceof ChatScreen;
        List<Module> enabledModules = ModuleManager.modules.stream()
                .filter(Module::isEnabled)
                .filter(module -> module != arrayListModule)
                .filter(module -> module.getCategory() != Module.Category.HUD)
                .sorted(Comparator.comparingDouble(this::getRowWidth).reversed())
                .toList();

        appearance = MathHelper.lerp(0.16f, appearance, (arrayListModule.isEnabled() && (!enabledModules.isEmpty() || editing)) ? 1f : 0f);
        if (appearance < 0.01f) return;

        if (!initialPositioned) {
            x = mc.getWindow().getScaledWidth() - 118;
            initialPositioned = true;
        }

        updateHover();

        float scale = ArrayListHUD.size.getScale();
        float hoverScale = getHoverScale(0.02f);
        float hoverLift = getHoverLift(1.0f);
        float finalScale = scale * hoverScale;

        MatrixStack matrices = context.getMatrices();

        for (Module module : ModuleManager.modules) {
            if (module == arrayListModule || module.getCategory() == Module.Category.HUD) continue;
            float target = module.isEnabled() ? 1f : 0f;
            float current = moduleAnimations.getOrDefault(module.getName(), target);
            moduleAnimations.put(module.getName(), MathHelper.lerp(0.18f, current, target));
        }

        List<RowEntry> rows = new ArrayList<>();
        for (Module module : ModuleManager.modules) {
            if (module == arrayListModule || module.getCategory() == Module.Category.HUD) continue;

            float anim = moduleAnimations.getOrDefault(module.getName(), 0f);
            if (anim <= 0.02f && !module.isEnabled()) continue;

            String suffix = module.getSuffix();
            float rowWidth = getRowWidth(module);
            rows.add(new RowEntry(module.getName(), suffix == null ? "" : suffix, rowWidth, anim));
        }

        rows.sort(Comparator.comparingDouble(RowEntry::animatedWidth).reversed());

        if (rows.isEmpty() && editing) {
            rows.add(new RowEntry("ArrayList", "", 78f, 1f));
        }

        float maxRowWidth = 76f;
        float totalHeight = 0f;
        for (RowEntry row : rows) {
            maxRowWidth = Math.max(maxRowWidth, row.animatedWidth());
            totalHeight += ROW_HEIGHT * row.alpha;
        }

        width = MathHelper.lerp(0.16f, width, maxRowWidth);
        height = MathHelper.lerp(0.16f, height, Math.max(ROW_HEIGHT, totalHeight));

        matrices.push();
        matrices.translate(x, y + hoverLift, 0);
        matrices.scale(finalScale, finalScale, 1f);

        float drawY = 0f;
        for (RowEntry row : rows) {
            if (row.alpha() <= 0.03f) continue;

            float rowWidth = row.animatedWidth();
            float rowX = width - rowWidth;
            drawRow(context, rowX, drawY, row);
            drawY += ROW_HEIGHT * row.alpha();
        }

        matrices.pop();
    }

    private void drawRow(DrawContext context, float rowX, float rowY, RowEntry row) {
        MatrixStack matrices = context.getMatrices();
        float alpha = row.alpha * appearance;
        float rowWidth = row.animatedWidth();
        float rowHeight = ROW_HEIGHT - 1.5f;

        int accent = ArrayListHUD.useClientColor.get() ? ClientColor.getColor() : ArrayListHUD.color.getColor();
        boolean useClient = ArrayListHUD.useClientColor.get();
        int bgBase = HudStyle.getPanelColor(accent, useClient);
        int borderBase = HudStyle.getCardColor(accent, useClient);
        int bg = Render.reAlpha(bgBase, alpha * 0.92f);
        int border = Render.reAlpha(borderBase, alpha * 0.45f);
        int textColor = Render.reAlpha(HudStyle.getTextColor(accent, useClient), alpha);
        int suffixColor = Render.reAlpha(HudStyle.getSubTextColor(accent, useClient), alpha * 0.9f);

        Render.roundedRect(matrices, rowX - 0.45f, rowY - 0.45f, rowWidth + 0.9f, rowHeight + 0.9f, 6.9f, border);
        Render.roundedRect(matrices, rowX, rowY, rowWidth, rowHeight, 6.5f, bg);

        float textY = rowY + NAME_TEXT_OFFSET_Y;
        float nameWidth = fontSmall.getWidth(row.name) * TEXT_SCALE;

        matrices.push();
        matrices.translate(rowX + 5f, textY, 0);
        matrices.scale(TEXT_SCALE, TEXT_SCALE, 1f);
        fontSmall.draw(context, row.name, 0, 0, textColor);
        matrices.pop();

        if (!row.suffix.isEmpty()) {
            float suffixWidth = fontSmall.getWidth(row.suffix) * SUFFIX_SCALE;
            float minSuffixX = rowX + 5f + nameWidth + 4f;
            float suffixX = Math.max(minSuffixX, rowX + rowWidth - suffixWidth - 6f);

            matrices.push();
            matrices.translate(suffixX, rowY + SUFFIX_TEXT_OFFSET_Y, 0);
            matrices.scale(SUFFIX_SCALE, SUFFIX_SCALE, 1f);
            fontSmall.draw(context, row.suffix, 0, 0, suffixColor);
            matrices.pop();
        }
    }

    private float getRowWidth(Module module) {
        String suffix = module.getSuffix();
        float base = fontSmall.getWidth(module.getName()) * TEXT_SCALE;
        float suffixWidth = suffix == null || suffix.isEmpty() ? 0f : (fontSmall.getWidth(suffix) * SUFFIX_SCALE) + 6f;
        return base + suffixWidth + 12f;
    }

    @Override public int getX() { return x; }
    @Override public int getY() { return y; }
    @Override public int getWidth() { return (int) (width * ArrayListHUD.size.getScale()); }
    @Override public int getHeight() { return (int) (height * ArrayListHUD.size.getScale()); }
    @Override public void setX(int x) { this.x = x; this.initialPositioned = true; }
    @Override public void setY(int y) { this.y = y; }
    @Override public String getName() { return "ArrayList"; }

    @Override
    public void clampToScreen(int margin) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) return;

        int screenW = client.getWindow().getScaledWidth();
        int screenH = client.getWindow().getScaledHeight();
        int maxX = Math.max(SCREEN_MARGIN, screenW - getWidth() - SCREEN_MARGIN);
        int maxY = Math.max(SCREEN_MARGIN, screenH - getHeight() - SCREEN_MARGIN);

        x = MathHelper.clamp(x, SCREEN_MARGIN, maxX);
        y = MathHelper.clamp(y, SCREEN_MARGIN, maxY);
    }

    private record RowEntry(String name, String suffix, float width, float alpha) {
        float animatedWidth() { return Math.max(30f, width * alpha); }
    }
}