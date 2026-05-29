package fun.nightvisuals.gui.utils;

import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.module.visuals.GuiParticles;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.render.Render;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static fun.nightvisuals.render.font.UIFont.fontSmall;

public class GUIParticles {
    private final List<Particle> particles = new ArrayList<>();
    private final Random random = new Random();

    public GUIParticles() {
        checkAmount();
    }

    private void checkAmount() {
        int target = GuiParticles.amount.getValue().intValue();

        if (particles.size() < target) {
            for (int i = particles.size(); i < target; i++) particles.add(new Particle());
        } else if (particles.size() > target) {
            while (particles.size() > target) particles.remove(0);
        }
    }

    public void draw(DrawContext context, int mouseX, int mouseY) {
        if (!ConfigFetcher.getBool("guiParticles")) return;
        var module = ModuleManager.getModule(GuiParticles.class);
        if (module == null || !module.isEnabled()) return;

        checkAmount();

        MatrixStack matrices = context.getMatrices();
        String currentMode = GuiParticles.mode.getMode();
        int screenWidth = MinecraftClient.getInstance().getWindow().getScaledWidth();
        int screenHeight = MinecraftClient.getInstance().getWindow().getScaledHeight();

        for (Particle p : particles) {
            p.update(screenWidth, screenHeight, currentMode);
        }

        if (currentMode.equals("Линии")) {
            drawConnections(context);
        }

        for (Particle p : particles) {
            int color = Render.reAlpha(ClientColor.getTextColor(), 0.4f);

            switch (currentMode) {
                case "Круги":
                    Render.roundedRect(context, p.x, p.y, p.size, p.size, p.size / 2f, color);
                    break;

                case "Линии":
                    Render.roundedRect(context, p.x - 0.5f, p.y - 0.5f, 1.5f, 1.5f, 0.5f, color);
                    break;

                case "Снег":
                    p.vy += 0.01f;
                    if (p.vy > 0.5f) p.vy = 0.5f;

                    matrices.push();
                    matrices.translate(p.x, p.y, 0);
                    float snowScale = p.size * 0.3f;
                    matrices.scale(snowScale, snowScale, 1);
                    if (fontSmall != null) {
                        fontSmall.draw(context, "*", 0, 0, color);
                    } else {
                        Render.roundedRect(context, 0, 0, 2, 2, 1, color);
                    }
                    matrices.pop();
                    break;

                case "Листья":
                    drawLeaf(context, p);
                    break;
            }
        }
    }

    private void drawConnections(DrawContext context) {
        for (int i = 0; i < particles.size(); i++) {
            Particle p = particles.get(i);
            for (int j = i + 1; j < particles.size(); j++) {
                Particle other = particles.get(j);
                float dist = (float) Math.hypot(p.x - other.x, p.y - other.y);

                if (dist < 50.0f) {
                    float alphaPc = 1.0f - (dist / 50.0f);
                    int alpha = (int) (alphaPc * 255.0f);
                    int color = (alpha << 24) | (255 << 16) | (255 << 8) | 255;
                    Render.line(context, p.x, p.y, other.x, other.y, 1.0f, color);
                }
            }
        }
    }

    private void drawLeaf(DrawContext context, Particle p) {
        MatrixStack matrices = context.getMatrices();
        float size = Math.max(2.4f, p.size * 2.0f);
        int leafColor = getLeafRenderColor();
        int veinColor = darken(leafColor, 0.58f);

        matrices.push();
        matrices.translate(p.x, p.y, 0);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(p.rotation));

        Render.roundedRect(context, -size * 0.18f, -size * 0.46f, size * 0.36f, size * 0.92f, size * 0.18f, leafColor);
        Render.roundedRect(context, -size * 0.46f, -size * 0.18f, size * 0.92f, size * 0.36f, size * 0.18f, Render.reAlpha(leafColor, 0.92f));
        Render.line(context, 0.0f, -size * 0.46f, 0.0f, size * 0.54f, 0.8f, Render.reAlpha(veinColor, 0.82f));
        Render.line(context, 0.0f, size * 0.30f, size * 0.34f, size * 0.56f, 0.7f, Render.reAlpha(veinColor, 0.56f));
        Render.line(context, 0.0f, size * 0.18f, -size * 0.30f, size * 0.42f, 0.7f, Render.reAlpha(veinColor, 0.50f));

        matrices.pop();
    }

    private int getLeafRenderColor() {
        Color leaf = GuiParticles.leavesColor.getJavaColor();
        return new Color(leaf.getRed(), leaf.getGreen(), leaf.getBlue(), leaf.getAlpha()).getRGB();
    }

    private int darken(int color, float factor) {
        int a = (color >> 24) & 0xFF;
        int r = Math.max(0, Math.min(255, (int) (((color >> 16) & 0xFF) * factor)));
        int g = Math.max(0, Math.min(255, (int) (((color >> 8) & 0xFF) * factor)));
        int b = Math.max(0, Math.min(255, (int) ((color & 0xFF) * factor)));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private class Particle {
        float x, y, vx, vy, size, rotation, spin, swayPhase;

        Particle() {
            reset(MinecraftClient.getInstance().getWindow().getScaledWidth(),
                    MinecraftClient.getInstance().getWindow().getScaledHeight(), "Circles");
        }

        void reset(int w, int h, String mode) {
            x = random.nextFloat() * w;
            y = random.nextFloat() * h;
            vx = (random.nextFloat() - 0.5f) * 1.0f;
            vy = (random.nextFloat() - 0.5f) * 1.0f;
            size = 1 + random.nextFloat() * 2.5f;
            rotation = random.nextFloat() * 360.0f;
            spin = (random.nextFloat() - 0.5f) * 1.8f;
            swayPhase = random.nextFloat() * 6.2831855f;

            if (mode.equals("Листья")) {
                x = random.nextFloat() * w;
                y = random.nextFloat() * h;
                vx = (random.nextFloat() - 0.5f) * 0.22f;
                vy = 0.04f + random.nextFloat() * 0.08f;
                size = 1.6f + random.nextFloat() * 2.8f;
                spin = (random.nextFloat() - 0.5f) * 1.2f;
            }
        }

        void update(int w, int h, String mode) {
            if (mode.equals("Листья")) {
                swayPhase += 0.045f;
                x += vx + (float) Math.sin(swayPhase) * 0.22f;
                y += vy;
                vy += 0.0025f;
                if (vy > 0.26f) vy = 0.26f;
                rotation += spin;
                if (x < -20 || x > w + 20 || y < -20 || y > h + 20) reset(w, h, mode);
                return;
            }

            x += vx;
            y += vy;
            if (x < -10 || x > w + 10 || y < -10 || y > h + 10) reset(w, h, mode);
        }
    }
}