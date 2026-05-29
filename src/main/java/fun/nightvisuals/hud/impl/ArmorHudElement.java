package fun.nightvisuals.hud.impl;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.hud.HudElement;
import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.hud.ArmorHUD;
import fun.nightvisuals.protection.ConfigFetcher;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;

import static fun.nightvisuals.render.font.UIFont.fontSmall;

public class ArmorHudElement implements HudElement {
    private int x = 10, y = 10;
    private static final int SLOT_SIZE = 18;
    private static final int SLOT_COUNT = 4;
    private static final int PAD = 4;
    private static final int LABEL_HEIGHT = 9;

    private float getScale() {
        return ArmorHUD.size.getScale();
    }

    @Override
    public void render(DrawContext context) {
        if (!ConfigFetcher.getBool("armorHUD")) return;
        MinecraftClient client = MinecraftClient.getInstance();

        ArmorHUD module = ModuleManager.getModule(ArmorHUD.class);
        if (client.player == null || module == null || !module.isEnabled()) return;

        updateHover();

        float scale = getScale();
        float hoverScale = getHoverScale(0.03f);
        float hoverLift = getHoverLift(1.5f);
        float finalScale = scale * hoverScale;

        int baseX = x;
        int baseY = y;
        int itemRowY = PAD + LABEL_HEIGHT;
        String[] durabilityLabels = new String[SLOT_COUNT];
        int[] durabilityColors = new int[SLOT_COUNT];

        MatrixStack matrices = context.getMatrices();

        matrices.push();
        matrices.translate(baseX, baseY + hoverLift, 0);
        matrices.scale(finalScale, finalScale, 1.0f);

        for (int i = 0; i < SLOT_COUNT; i++) {
            ItemStack stack = client.player.getInventory().armor.get(3 - i);
            int slotX = PAD + i * SLOT_SIZE + 1;

            if (!stack.isEmpty()) {
                RenderSystem.enableDepthTest();
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                context.drawItem(stack, slotX, itemRowY);
                context.drawStackOverlay(client.textRenderer, stack, slotX, itemRowY);

                if (stack.isDamageable()) {
                    double damage = ((double) (stack.getMaxDamage() - stack.getDamage()) / stack.getMaxDamage()) * 100;
                    durabilityLabels[i] = (int) damage + "%";
                    durabilityColors[i] = ArmorHUD.textColor.getColor();
                }
            }
        }

        context.draw();
        matrices.pop();

        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);

        for (int i = 0; i < SLOT_COUNT; i++) {
            String durability = durabilityLabels[i];
            if (durability == null) continue;

            int slotX = PAD + i * SLOT_SIZE + 1;
            float textScale = Math.max(0.5f, Math.min(0.72f, finalScale * 0.44f));
            float textWidth = fontSmall.getWidth(durability) * textScale;
            float textX = baseX + (slotX + 8f) * finalScale - (textWidth / 2f);
            float textY = baseY + hoverLift + Math.max(0f, 4.0f * finalScale);

            matrices.push();
            matrices.translate(textX, textY, 0);
            matrices.scale(textScale, textScale, 1.0f);
            fontSmall.draw(context, durability, 1f, 1f, 0x90000000);
            fontSmall.draw(context, durability, 0f, 0f, durabilityColors[i]);
            matrices.pop();
        }
    }

    @Override public int getX() { return x; }
    @Override public int getY() { return y; }
    @Override public int getWidth() { return (int) ((PAD * 2 + SLOT_COUNT * SLOT_SIZE) * getScale()); }
    @Override public int getHeight() { return (int) ((PAD * 2 + LABEL_HEIGHT + SLOT_SIZE) * getScale()); }
    @Override public void setX(int x) { this.x = x; }
    @Override public void setY(int y) { this.y = y; }
    @Override public String getName() { return "ArmorHud"; }
}