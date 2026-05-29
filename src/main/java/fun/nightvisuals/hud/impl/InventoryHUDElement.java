package fun.nightvisuals.hud.impl;

import fun.nightvisuals.render.Render;
import fun.nightvisuals.hud.HudElement;
import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.hud.InventoryHUD;
import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.protection.ConfigFetcher;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;

public class InventoryHUDElement implements HudElement {
    private final MinecraftClient mc = MinecraftClient.getInstance();
    private int x = 10, y = 100;

    private static final int SLOT_SIZE = 18;
    private static final int COLS = 9;
    private static final int ROWS = 3;
    private static final int PAD = 4;

    @Override
    public void render(DrawContext context) {
        if (!ConfigFetcher.getBool("inventoryHUD")) return;

        InventoryHUD module = ModuleManager.getModule(InventoryHUD.class);
        if (mc.player == null || module == null || !module.isEnabled()) return;

        updateHover();

        float scale = InventoryHUD.size.getScale();
        float hoverScale = getHoverScale(0.03f);
        float hoverLift = getHoverLift(1.5f);
        float finalScale = scale * hoverScale;

        int baseW = COLS * SLOT_SIZE;
        int baseH = ROWS * SLOT_SIZE;

        MatrixStack matrices = context.getMatrices();

        matrices.push();
        matrices.translate(x, y + hoverLift, 300);
        matrices.scale(finalScale, finalScale, 1.0f);

        int accent = InventoryHUD.useClientColor.get() ? ClientColor.getColor() : InventoryHUD.color.getColor();
        int bgColor = InventoryHUD.useClientColor.get() ? ClientColor.getBGColor() : mix(accent, 0xFF000000, 0.82f);
        int slotColor = InventoryHUD.useClientColor.get() ? ClientColor.getCardColor() : mix(accent, 0xFF000000, 0.72f);
        int slotBorderColor = InventoryHUD.useClientColor.get() ? ClientColor.getBorderColor() : mix(accent, 0xFFFFFFFF, 0.18f);

        if (InventoryHUD.background.get()) {
            Render.roundedRect(matrices, -PAD, -PAD, baseW + PAD * 2, baseH + PAD * 2, 5,
                    Render.reAlpha(bgColor, 0.35f));
        }

        if (InventoryHUD.slotBackground.get()) {
            for (int row = 0; row < ROWS; row++) {
                for (int col = 0; col < COLS; col++) {
                    int slotX = col * SLOT_SIZE;
                    int slotY = row * SLOT_SIZE;
                    Render.roundedRect(matrices, slotX, slotY, SLOT_SIZE - 1, SLOT_SIZE - 1, 2,
                            Render.reAlpha(slotColor, 0.15f));
                    Render.roundedRect(matrices, slotX - 0.35f, slotY - 0.35f, SLOT_SIZE - 0.3f, SLOT_SIZE - 0.3f, 2.2f,
                            Render.reAlpha(slotBorderColor, 0.08f));
                }
            }
        }
        matrices.pop();

        matrices.push();
        matrices.translate(x, y + hoverLift, 300);
        matrices.scale(finalScale, finalScale, 1.0f);

        DiffuseLighting.enableGuiDepthLighting();

        for (int i = 0; i < ROWS * COLS; i++) {
            ItemStack stack = mc.player.getInventory().main.get(i + 9);
            if (stack.isEmpty()) continue;

            int col = i % COLS;
            int row = i / COLS;
            int itemX = col * SLOT_SIZE + 1;
            int itemY = row * SLOT_SIZE + 1;

            context.drawItem(stack, itemX, itemY);
            context.drawStackOverlay(mc.textRenderer, stack, itemX, itemY);
        }

        DiffuseLighting.disableGuiDepthLighting();
        context.draw();
        matrices.pop();
    }

    @Override public int getX() { return x; }
    @Override public int getY() { return y; }
    @Override public void setX(int x) { this.x = x; }
    @Override public void setY(int y) { this.y = y; }

    @Override
    public int getWidth() {
        return (int) ((COLS * SLOT_SIZE + PAD * 2) * InventoryHUD.size.getScale());
    }

    @Override
    public int getHeight() {
        return (int) ((ROWS * SLOT_SIZE + PAD * 2) * InventoryHUD.size.getScale());
    }

    @Override public String getName() { return "InventoryHUD"; }

    private int mix(int base, int accent, float factor) {
        factor = Math.max(0f, Math.min(1f, factor));
        int br = (base >> 16) & 0xFF;
        int bg = (base >> 8) & 0xFF;
        int bb = base & 0xFF;
        int ar = (accent >> 16) & 0xFF;
        int ag = (accent >> 8) & 0xFF;
        int ab = accent & 0xFF;
        int r = (int) (br + (ar - br) * factor);
        int g = (int) (bg + (ag - bg) * factor);
        int b = (int) (bb + (ab - bb) * factor);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}