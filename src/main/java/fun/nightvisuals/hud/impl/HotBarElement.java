package fun.nightvisuals.hud.impl;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.hud.HudElement;
import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.hud.HotBar;
import fun.nightvisuals.module.render.Animations;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.render.Render;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.HungerManager;
import net.minecraft.item.ItemStack;
import net.minecraft.client.render.*;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.gui.DrawContext;
import org.joml.Matrix4f;

public class HotBarElement implements HudElement {

    private int x, y;
    private float selectedAnim = 0f;
    private long lastAnimationUpdateMs = System.currentTimeMillis();

    private float animatedHealthPercent = 1f;
    private float animatedHungerPercent = 1f;
    private float animatedAbsorptionPercent = 0f;
    private float animatedAirPercent = 1f;

    private static final int SLOT_SIZE = 20;
    private static final int SLOT_GAP = 1;
    private static final int PADDING = 3;
    private static final int SLOTS = 9;

    private static final int BAR_W = SLOTS * SLOT_SIZE + (SLOTS - 1) * SLOT_GAP + PADDING * 2;
    private static final int BAR_H = SLOT_SIZE + PADDING * 2;

    @Override
    public void render(DrawContext context) {
        if (!ConfigFetcher.getBool("hotBar")) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;

        HotBar module = ModuleManager.getModule(HotBar.class);
        if (module == null || !module.isEnabled()) return;

        if (!HotBar.hotbarMode.is("Кастом")) return;

        int screenW = client.getWindow().getScaledWidth();
        int screenH = client.getWindow().getScaledHeight();

        this.x = screenW / 2 - BAR_W / 2;
        this.y = screenH - BAR_H + 2;

        int accentColor = HotBar.useClientColor.get() ? fun.nightvisuals.module.render.ClientColor.getColor() : HotBar.color.getColor();
        float alpha = HotBar.alpha.getFloat();

        int barBg = withAlpha(0x111111, alpha * 0.90f);
        int bgColor = withAlpha(0x0D0D0D, alpha * 0.85f);
        int selected = client.player.getInventory().selectedSlot;
        long now = System.currentTimeMillis();
        long deltaMs = Math.max(0L, now - lastAnimationUpdateMs);
        lastAnimationUpdateMs = now;

        Animations animations = ModuleManager.getModule(Animations.class);
        boolean animatedHotbar = animations != null && animations.isEnabled() && Animations.hotbar.get();
        selectedAnim = animatedHotbar ? Animations.smooth(selectedAnim, selected, 12.0f, deltaMs) : selected;

        MatrixStack matrices = context.getMatrices();

        if (HotBar.glow.get()) {
            for (int i = 4; i > 0; i--) {
                float offset = i * 3.5f;
                float glowAlpha = alpha * (0.07f - i * 0.012f);
                if (glowAlpha <= 0) continue;
                Render.roundedRect(matrices,
                        x - offset, y - offset,
                        BAR_W + offset * 2, BAR_H + offset * 2,
                        14f + offset,
                        withAlpha(accentColor, glowAlpha));
            }
        }

        if (HotBar.barBackground.get()) {
            Render.roundedRect(matrices, x, y, BAR_W, BAR_H, 12f, barBg);
            Render.roundedRectRing(matrices, x, y, BAR_W, BAR_H, 12f, 1f, withAlpha(accentColor, alpha * 0.35f));
        }

        float selectedSlotX = x + PADDING + selectedAnim * (SLOT_SIZE + SLOT_GAP);
        int selectedSlotY = y + PADDING;

        if (HotBar.selectionHighlight.get()) {
            Render.roundedRect(matrices, selectedSlotX - 4, selectedSlotY - 4, SLOT_SIZE + 8, SLOT_SIZE + 8, 10f, withAlpha(accentColor, alpha * 0.12f));
            Render.roundedRect(matrices, selectedSlotX - 2, selectedSlotY - 2, SLOT_SIZE + 4, SLOT_SIZE + 4, 8f, withAlpha(accentColor, alpha * 0.22f));
            Render.roundedRectRing(matrices, selectedSlotX - 2, selectedSlotY - 2, SLOT_SIZE + 4, SLOT_SIZE + 4, 8f, 1.5f, withAlpha(accentColor, alpha * 0.90f));
        }

        if (HotBar.slotBackground.get()) {
            for (int i = 0; i < SLOTS; i++) {
                int sx = x + PADDING + i * (SLOT_SIZE + SLOT_GAP);
                int sy = y + PADDING;
                Render.roundedRect(matrices, sx, sy, SLOT_SIZE, SLOT_SIZE, 6f, bgColor);
                Render.roundedRectRing(matrices, sx, sy, SLOT_SIZE, SLOT_SIZE, 6f, 0.8f, withAlpha(accentColor, alpha * 0.15f));
            }
        }

        ItemStack offhandStack = client.player.getOffHandStack();
        if (!offhandStack.isEmpty()) {
            int offhandGap = 4;
            int offBarW = SLOT_SIZE + PADDING * 2;
            int offBarH = BAR_H;
            int obx = x - offhandGap - offBarW;
            int oby = y;

            if (HotBar.glow.get()) {
                for (int i = 4; i > 0; i--) {
                    float offset = i * 3.5f;
                    float glowAlpha = alpha * (0.07f - i * 0.012f);
                    if (glowAlpha <= 0) continue;
                    Render.roundedRect(matrices,
                            obx - offset, oby - offset,
                            offBarW + offset * 2, offBarH + offset * 2,
                            14f + offset,
                            withAlpha(accentColor, glowAlpha));
                }
            }

            if (HotBar.barBackground.get()) {
                Render.roundedRect(matrices, obx, oby, offBarW, offBarH, 12f, barBg);
                Render.roundedRectRing(matrices, obx, oby, offBarW, offBarH, 12f, 1f, withAlpha(accentColor, alpha * 0.35f));
            }

            int osx = obx + PADDING;
            int osy = oby + PADDING;

            if (HotBar.slotBackground.get()) {
                Render.roundedRect(matrices, osx, osy, SLOT_SIZE, SLOT_SIZE, 6f, bgColor);
                Render.roundedRectRing(matrices, osx, osy, SLOT_SIZE, SLOT_SIZE, 6f, 0.8f, withAlpha(accentColor, alpha * 0.15f));
            }

            context.drawItem(offhandStack, osx + 2, osy + 2);
            context.drawStackOverlay(client.textRenderer, offhandStack, osx + 2, osy + 2);
            context.draw();
        }

        for (int i = 0; i < SLOTS; i++) {
            int sx = x + PADDING + i * (SLOT_SIZE + SLOT_GAP);
            int sy = y + PADDING;
            ItemStack stack = client.player.getInventory().main.get(i);
            if (!stack.isEmpty()) {
                context.drawItem(stack, sx + 2, sy + 2);
                context.drawStackOverlay(client.textRenderer, stack, sx + 2, sy + 2);
            }
        }
        context.draw();

        float nextBarY = y - 2f;

        boolean vanillaXpVisible = !HotBar.showExperience.get() && HotBar.showVanillaExperienceInCustom.get();
        if (vanillaXpVisible) {
            nextBarY -= 7f;
        }

        if (!HotBar.showExperience.get()
                && HotBar.showVanillaExperienceInCustom.get()
                && HotBar.showStatusBars.get()
                && client.player.experienceLevel > 0) {
            String lvlStr = String.valueOf(client.player.experienceLevel);
            float xpBarW = BAR_W - PADDING * 2;
            float xpBarX = x + PADDING;
            drawShadowText(context, lvlStr,
                    xpBarX + xpBarW + 3f, y - 4f,
                    withAlpha(0x80FF20, alpha));
        }

        if (HotBar.showExperience.get()) {
            float xpProgress = client.player.experienceProgress;
            int xpLevel = client.player.experienceLevel;

            float xpBarY = nextBarY;
            float xpBarW = BAR_W - PADDING * 2;
            float xpBarH = 3f;
            float xpBarX = x + PADDING;

            Render.roundedRect(matrices, xpBarX, xpBarY, xpBarW, xpBarH, 1.5f,
                    withAlpha(0x0D0D0D, alpha * 0.7f));

            if (xpProgress > 0) {
                float fillW = Math.max(3f, xpBarW * xpProgress);
                Render.roundedRect(matrices, xpBarX, xpBarY, fillW, xpBarH, 1.5f,
                        withAlpha(0x80FF20, alpha * 0.85f));
            }

            if (xpLevel > 0) {
                String lvlStr = String.valueOf(xpLevel);
                drawShadowText(context, lvlStr,
                        xpBarX + xpBarW + 3f, xpBarY - 2f,
                        withAlpha(0x80FF20, alpha));
            }

            nextBarY = xpBarY - 5f;
        }

        if (HotBar.showStatusBars.get()
                && !client.player.isCreative() && !client.player.isSpectator()) {
            float maxHealth = (float) client.player.getAttributeValue(EntityAttributes.MAX_HEALTH);
            float health = client.player.getHealth();
            float absorption = client.player.getAbsorptionAmount();

            float healthPercent = Math.min(1f, health / maxHealth);

            HungerManager hunger = client.player.getHungerManager();
            float hungerPercent = hunger.getFoodLevel() / 20f;

            animatedHealthPercent = Animations.smooth(animatedHealthPercent, healthPercent, 7.0f, deltaMs);
            animatedHungerPercent = Animations.smooth(animatedHungerPercent, hungerPercent, 7.0f, deltaMs);

            if (Math.abs(animatedHealthPercent - healthPercent) < 0.001f) animatedHealthPercent = healthPercent;
            if (Math.abs(animatedHungerPercent - hungerPercent) < 0.001f) animatedHungerPercent = hungerPercent;

            int hpColor = HotBar.healthColor.getColor();
            int hngColor = HotBar.hungerColor.getColor();

            boolean hasHungerEffect = client.player.hasStatusEffect(StatusEffects.HUNGER);
            int actualHngColor = hasHungerEffect ? 0x587D2C : hngColor;

            float statusBarH = 3f;
            float statusGap = 2f;
            float iconSpace = 8f;
            float halfW = (BAR_W - PADDING * 2 - statusGap) / 2f;
            float barDrawW = halfW - iconSpace;
            float barRadius = 1.5f;
            float hpScale = 0.5f;

            float statusY = nextBarY;
            float hpIconX = x + PADDING;
            float hpBarX = hpIconX + iconSpace;
            float hngIconX = x + PADDING + halfW + statusGap;
            float hngBarX = hngIconX + iconSpace;

            String hpVal = String.valueOf((int) Math.ceil(health));
            matrices.push();
            matrices.translate(hpIconX, statusY - 1f, 0);
            matrices.scale(hpScale, hpScale, 1f);
            drawShadowText(context, hpVal, 0, 0, withAlpha(hpColor, alpha * 0.95f));
            matrices.pop();

            Render.roundedRect(matrices, hpBarX, statusY, barDrawW, statusBarH, barRadius,
                    withAlpha(0x0D0D0D, alpha * 0.7f));
            if (animatedHealthPercent > 0) {
                float hpFillW = Math.max(barRadius * 2, barDrawW * animatedHealthPercent);
                Render.roundedRect(matrices, hpBarX, statusY, hpFillW, statusBarH, barRadius,
                        withAlpha(hpColor, alpha * 0.85f));
            }

            String hngVal = String.valueOf(hunger.getFoodLevel());
            matrices.push();
            matrices.translate(hngIconX, statusY - 1f, 0);
            matrices.scale(hpScale, hpScale, 1f);
            drawShadowText(context, hngVal, 0, 0, withAlpha(actualHngColor, alpha * 0.95f));
            matrices.pop();

            Render.roundedRect(matrices, hngBarX, statusY, barDrawW, statusBarH, barRadius,
                    withAlpha(0x0D0D0D, alpha * 0.7f));
            if (animatedHungerPercent > 0) {
                float hngFillW = Math.max(barRadius * 2, barDrawW * animatedHungerPercent);
                Render.roundedRect(matrices, hngBarX, statusY, hngFillW, statusBarH, barRadius,
                        withAlpha(actualHngColor, alpha * 0.85f));
            }

            nextBarY = statusY - 5f;

            boolean hasAbsorption = absorption > 0 || animatedAbsorptionPercent > 0.001f;
            int maxAir = client.player.getMaxAir();
            int currentAir = client.player.getAir();
            boolean showAir = HotBar.showAirBar.get() && currentAir < maxAir;

            boolean needExtraRow = hasAbsorption || showAir;

            if (needExtraRow) {
                if (hasAbsorption) {
                    int absColor = 0xFFA500;

                    if (absorption > 0) {
                        float absorptionPercent = Math.min(1f, absorption / maxHealth);
                        animatedAbsorptionPercent = Animations.smooth(animatedAbsorptionPercent, absorptionPercent, 7.0f, deltaMs);
                        if (Math.abs(animatedAbsorptionPercent - absorptionPercent) < 0.001f) {
                            animatedAbsorptionPercent = absorptionPercent;
                        }
                    } else {
                        animatedAbsorptionPercent = Animations.smooth(animatedAbsorptionPercent, 0f, 7.0f, deltaMs);
                        if (animatedAbsorptionPercent < 0.001f) animatedAbsorptionPercent = 0f;
                    }

                    if (animatedAbsorptionPercent > 0.001f) {
                        float absMaxPercent = Math.min(1f, absorption / maxHealth);
                        if (absorption <= 0) absMaxPercent = animatedAbsorptionPercent;
                        float absBarTotalW = Math.max(barDrawW * 0.25f, barDrawW * absMaxPercent);

                        float absFillW = absBarTotalW * (animatedAbsorptionPercent / Math.max(0.001f, absMaxPercent));
                        absFillW = Math.min(absFillW, absBarTotalW);

                        float fadeAlpha = absorption > 0 ? 1f : animatedAbsorptionPercent;

                        String absVal = String.valueOf((int) Math.ceil(absorption));
                        matrices.push();
                        matrices.translate(hpIconX, nextBarY - 1f, 0);
                        matrices.scale(hpScale, hpScale, 1f);
                        drawShadowText(context, absVal, 0, 0, withAlpha(absColor, alpha * 0.95f));
                        matrices.pop();

                        Render.roundedRect(matrices, hpBarX, nextBarY, absBarTotalW, statusBarH, barRadius,
                                withAlpha(0x0D0D0D, alpha * 0.7f * fadeAlpha));

                        if (absFillW > 0.5f) {
                            float absClampedW = Math.max(barRadius * 2, absFillW);
                            Render.roundedRect(matrices, hpBarX, nextBarY, absClampedW, statusBarH, barRadius,
                                    withAlpha(absColor, alpha * 0.9f * fadeAlpha));
                        }
                    }
                }

                if (showAir) {
                    float airPercent = Math.max(0f, (float) currentAir / (float) maxAir);

                    animatedAirPercent = Animations.smooth(animatedAirPercent, airPercent, 8.0f, deltaMs);
                    if (Math.abs(animatedAirPercent - airPercent) < 0.001f) animatedAirPercent = airPercent;

                    int airColor = 0x3DA8E0;

                    Render.roundedRect(matrices, hngIconX, nextBarY, halfW, statusBarH, barRadius,
                            withAlpha(0x0D0D0D, alpha * 0.7f));

                    if (animatedAirPercent > 0) {
                        float airFillW = Math.max(barRadius * 2, halfW * animatedAirPercent);
                        Render.roundedRect(matrices, hngIconX, nextBarY, airFillW, statusBarH, barRadius,
                                withAlpha(airColor, alpha * 0.85f));
                    }
                } else {
                    animatedAirPercent = Animations.smooth(animatedAirPercent, 1f, 8.0f, deltaMs);
                    if (Math.abs(animatedAirPercent - 1f) < 0.001f) animatedAirPercent = 1f;
                }
            } else {
                animatedAbsorptionPercent = Animations.smooth(animatedAbsorptionPercent, 0f, 7.0f, deltaMs);
                if (animatedAbsorptionPercent < 0.001f) animatedAbsorptionPercent = 0f;

                animatedAirPercent = Animations.smooth(animatedAirPercent, 1f, 8.0f, deltaMs);
                if (Math.abs(animatedAirPercent - 1f) < 0.001f) animatedAirPercent = 1f;
            }
        }

        if (selected >= 0 && selected < SLOTS && HotBar.indicator.get()) {
            String style = HotBar.indicatorStyle.getMode();
            if (style.equals("Треугольная")) {
                float triCX = selectedSlotX + SLOT_SIZE / 2f;
                float triTopY = y + BAR_H - 7f;
                float triBottomY = y + BAR_H - 2f;
                float triHalfW = 4f;
                drawTriangle(matrices.peek().getPositionMatrix(),
                        triCX, triTopY,
                        triCX - triHalfW, triBottomY,
                        triCX + triHalfW, triBottomY,
                        accentColor, alpha);
            } else if (style.equals("Квадратная")) {
                float sqSize = 4f;
                float sqX = selectedSlotX + SLOT_SIZE / 2f - sqSize / 2f;
                float sqY = y + BAR_H - sqSize - 2f;
                Render.roundedRect(matrices, sqX, sqY, sqSize, sqSize, 1f, withAlpha(accentColor, alpha));
            } else {
                Render.roundedRect(matrices, selectedSlotX + 4, y + BAR_H - 7, SLOT_SIZE - 8, 6f, 3f, withAlpha(accentColor, alpha * 0.25f));
                Render.roundedRect(matrices, selectedSlotX + 6, y + BAR_H - 5, SLOT_SIZE - 12, 3f, 3f, withAlpha(accentColor, alpha));
            }
        }
    }

    @SuppressWarnings("resource")
    private void drawTriangle(Matrix4f matrix, float x1, float y1, float x2, float y2, float x3, float y3,
                              int color, float alpha) {
        float a = Math.min(1f, Math.max(0f, alpha));
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
        buf.vertex(matrix, x1, y1, 0).color(r, g, b, a);
        buf.vertex(matrix, x2, y2, 0).color(r, g, b, a);
        buf.vertex(matrix, x3, y3, 0).color(r, g, b, a);
        BufferRenderer.drawWithGlobalProgram(buf.end());

        RenderSystem.disableBlend();
    }

    private static int withAlpha(int color, float alpha) {
        int a = Math.min(255, Math.max(0, (int) (alpha * 255)));
        return (a << 24) | (color & 0x00FFFFFF);
    }

    private void drawShadowText(DrawContext context, String text, float x, float y, int color) {
        MatrixStack matrices = context.getMatrices();
        MinecraftClient client = MinecraftClient.getInstance();
        matrices.push();
        matrices.translate(0.0f, 0.0f, 900.0f);
        client.textRenderer.draw(text, x, y, color, true, matrices.peek().getPositionMatrix(),
                client.getBufferBuilders().getEntityVertexConsumers(),
                net.minecraft.client.font.TextRenderer.TextLayerType.SEE_THROUGH, 0, 0xF000F0);
        matrices.pop();
    }

    @Override public void updateDragging(int mouseX, int mouseY) {}
    @Override public int getX() { return x; }
    @Override public int getY() { return y; }
    @Override public int getWidth() { return BAR_W; }
    @Override public int getHeight() { return BAR_H; }
    @Override public void setX(int x) { this.x = x; }
    @Override public void setY(int y) { this.y = y; }
    @Override public String getName() { return "HotBar"; }
}