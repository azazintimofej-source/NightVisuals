package fun.nightvisuals.module.visuals;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.render.Render;
import fun.nightvisuals.settings.BooleanSetting;
import fun.nightvisuals.settings.ColorSetting;
import fun.nightvisuals.settings.ModeSetting;
import fun.nightvisuals.settings.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;

import java.awt.Color;

@ModuleRegister(name = "Crosshair", description = "Настраиваемый прицел", category = Module.Category.VISUALS)
public class Crosshair extends Module {

    public static ModeSetting mode = new ModeSetting("Тип", "Плюсик", "Обычный", "Точка", "Плюсик");
    public static BooleanSetting dynamic = new BooleanSetting("Динамический", true);
    public static BooleanSetting colorOnTarget = new BooleanSetting("Цвет при наводке", true);
    public static BooleanSetting attackIndicator = new BooleanSetting("Индикатор атаки", true);
    public static BooleanSetting roundedIndicator = new BooleanSetting("Закругленный", true);
    public static BooleanSetting hideInF5 = new BooleanSetting("Отображать от F5", false);
    public static ColorSetting color = new ColorSetting("Цвет", new Color(0, 255, 255).getRGB());
    public static ColorSetting targetColor = new ColorSetting("Кастомный цвет", new Color(255, 0, 0).getRGB());
    public static NumberSetting radius = new NumberSetting("Радиус", 3.0f, 1.0f, 15.0f, 0.1f);
    public static NumberSetting thickness = new NumberSetting("Толщина", 1.0f, 0.5f, 5.0f, 0.1f);
    public static NumberSetting gap = new NumberSetting("Отступ", 2.0f, 0.0f, 10.0f, 0.1f);
    public static NumberSetting dynamicSpeed = new NumberSetting("Скорость динамики", 5.0f, 1.0f, 10.0f, 0.1f) {
        @Override
        public boolean isVisible() {
            return dynamic.get();
        }
    };

    private float indicatorAnim = 0f;
    private float animProgress = 0f;
    private boolean hasSwung = false;

    public Crosshair() {
        targetColor.setVisible(colorOnTarget::get);
        roundedIndicator.setVisible(attackIndicator::get);
        addSettings(mode, dynamic, dynamicSpeed, colorOnTarget, targetColor, attackIndicator, roundedIndicator, hideInF5, color, radius, thickness, gap);
    }

    public void onRenderHud(MatrixStack matrices) {
        if (!ConfigFetcher.getBool("crosshair")) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;

        if (!hideInF5.get() && !mc.options.getPerspective().isFirstPerson()) {
            return;
        }

        int centerX = mc.getWindow().getScaledWidth() / 2;
        int centerY = mc.getWindow().getScaledHeight() / 2;

        float baseRadius = radius.getFloat();
        float baseGap = gap.getFloat();
        float thick = thickness.getFloat();
        float dynamicOffset = 0f;

        if (dynamic.get()) {
            if (mc.options.attackKey.isPressed()) {
                if (!hasSwung) {
                    animProgress = 1.0f;
                    hasSwung = true;
                }
            } else {
                hasSwung = false;
            }

            if (animProgress > 0f) {
                float speedStep = dynamicSpeed.getFloat() * 0.015f;
                animProgress -= speedStep;
                if (animProgress < 0f) {
                    animProgress = 0f;
                }
                dynamicOffset = (float) Math.sin(animProgress * Math.PI) * 8.0f;
            }
        } else {
            animProgress = 0f;
        }

        float finalGap = baseGap + dynamicOffset;
        float finalRadius = baseRadius + dynamicOffset;

        setupRender();
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        Color baseColor = color.getJavaColor();
        float red = baseColor.getRed() / 255f;
        float green = baseColor.getGreen() / 255f;
        float blue = baseColor.getBlue() / 255f;

        if (colorOnTarget.get() && mc.targetedEntity instanceof LivingEntity target && target.isAlive()) {
            Color hoverColor = targetColor.getJavaColor();
            red = hoverColor.getRed() / 255f;
            green = hoverColor.getGreen() / 255f;
            blue = hoverColor.getBlue() / 255f;
        }

        switch (mode.getMode()) {
            case "Точка" -> drawPoint(matrix, centerX, centerY, thick + (dynamicOffset * 0.15f), red, green, blue, 1.0f);
            case "Плюсик" -> drawPlus(matrix, centerX, centerY, finalGap, finalRadius, thick, red, green, blue, 1.0f);
            case "Обычный" -> {
                drawPoint(matrix, centerX, centerY, thick, red, green, blue, 1.0f);
                drawCircle(matrix, centerX, centerY, finalRadius, thick, red, green, blue, 1.0f);
            }
            default -> {
            }
        }

        if (attackIndicator.get()) {
            float attackCooldown = mc.player.getAttackCooldownProgress(0f);
            indicatorAnim = MathHelper.lerp(0.2f, indicatorAnim, attackCooldown);

            if (indicatorAnim < 0.99f) {
                float lineWidth = finalRadius * 2f;
                float lineHeight = 1.5f;
                float lineX = centerX - lineWidth / 2f;
                float lineY = centerY + finalGap + finalRadius + 3f;

                if (roundedIndicator.get()) {
                    float roundedWidth = Math.max(lineWidth, 8.0f);
                    float roundedHeight = Math.max(lineHeight, 2.6f);
                    float roundedX = centerX - roundedWidth / 2f;
                    float roundedY = lineY - (roundedHeight - lineHeight) / 2f;
                    float fillWidth = roundedWidth * indicatorAnim;
                    float cornerRadius = Math.min(1.2f, roundedHeight * 0.42f);
                    int bgColor = Render.reAlpha(0xFF000000, 0.4f);
                    int fillColor = ((255 & 255) << 24)
                            | (((int) (red * 255f) & 255) << 16)
                            | (((int) (green * 255f) & 255) << 8)
                            | ((int) (blue * 255f) & 255);
                    Render.roundedRect(matrices, roundedX, roundedY, roundedWidth, roundedHeight, cornerRadius, bgColor);
                    if (fillWidth > 0.01f) {
                        Render.roundedRect(matrices, roundedX, roundedY, fillWidth, roundedHeight, Math.min(cornerRadius, fillWidth * 0.5f), fillColor);
                    }
                } else {
                    drawRect(matrix, lineX, lineY, lineWidth, lineHeight, 0f, 0f, 0f, 0.4f);
                    drawRect(matrix, lineX, lineY, lineWidth * indicatorAnim, lineHeight, red, green, blue, 1.0f);
                }
            }
        }

        endRender();
    }

    private void drawRect(Matrix4f matrix, float x, float y, float width, float height,
                          float red, float green, float blue, float alpha) {
        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        buffer.vertex(matrix, x, y, 0).color(red, green, blue, alpha);
        buffer.vertex(matrix, x, y + height, 0).color(red, green, blue, alpha);
        buffer.vertex(matrix, x + width, y + height, 0).color(red, green, blue, alpha);
        buffer.vertex(matrix, x + width, y, 0).color(red, green, blue, alpha);
        BufferRenderer.drawWithGlobalProgram(buffer.end());
    }

    private void drawPoint(Matrix4f matrix, float x, float y, float size, float red, float green, float blue, float alpha) {
        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        buffer.vertex(matrix, x - size, y - size, 0).color(red, green, blue, alpha);
        buffer.vertex(matrix, x - size, y + size, 0).color(red, green, blue, alpha);
        buffer.vertex(matrix, x + size, y + size, 0).color(red, green, blue, alpha);
        buffer.vertex(matrix, x + size, y - size, 0).color(red, green, blue, alpha);
        BufferRenderer.drawWithGlobalProgram(buffer.end());
    }

    private void drawPlus(Matrix4f matrix, float x, float y, float gapValue, float length, float thick,
                          float red, float green, float blue, float alpha) {
        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);

        buffer.vertex(matrix, x - thick / 2f, y - gapValue - length, 0).color(red, green, blue, alpha);
        buffer.vertex(matrix, x - thick / 2f, y - gapValue, 0).color(red, green, blue, alpha);
        buffer.vertex(matrix, x + thick / 2f, y - gapValue, 0).color(red, green, blue, alpha);
        buffer.vertex(matrix, x + thick / 2f, y - gapValue - length, 0).color(red, green, blue, alpha);

        buffer.vertex(matrix, x - thick / 2f, y + gapValue, 0).color(red, green, blue, alpha);
        buffer.vertex(matrix, x - thick / 2f, y + gapValue + length, 0).color(red, green, blue, alpha);
        buffer.vertex(matrix, x + thick / 2f, y + gapValue + length, 0).color(red, green, blue, alpha);
        buffer.vertex(matrix, x + thick / 2f, y + gapValue, 0).color(red, green, blue, alpha);

        buffer.vertex(matrix, x - gapValue - length, y - thick / 2f, 0).color(red, green, blue, alpha);
        buffer.vertex(matrix, x - gapValue - length, y + thick / 2f, 0).color(red, green, blue, alpha);
        buffer.vertex(matrix, x - gapValue, y + thick / 2f, 0).color(red, green, blue, alpha);
        buffer.vertex(matrix, x - gapValue, y - thick / 2f, 0).color(red, green, blue, alpha);

        buffer.vertex(matrix, x + gapValue, y - thick / 2f, 0).color(red, green, blue, alpha);
        buffer.vertex(matrix, x + gapValue, y + thick / 2f, 0).color(red, green, blue, alpha);
        buffer.vertex(matrix, x + gapValue + length, y + thick / 2f, 0).color(red, green, blue, alpha);
        buffer.vertex(matrix, x + gapValue + length, y - thick / 2f, 0).color(red, green, blue, alpha);

        BufferRenderer.drawWithGlobalProgram(buffer.end());
    }

    private void drawCircle(Matrix4f matrix, float x, float y, float radiusValue, float thick,
                            float red, float green, float blue, float alpha) {
        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
        for (int i = 0; i <= 360; i += 10) {
            double angle = Math.toRadians(i);
            float outerX = x + (float) Math.cos(angle) * (radiusValue + thick / 2f);
            float outerY = y + (float) Math.sin(angle) * (radiusValue + thick / 2f);
            float innerX = x + (float) Math.cos(angle) * (radiusValue - thick / 2f);
            float innerY = y + (float) Math.sin(angle) * (radiusValue - thick / 2f);
            buffer.vertex(matrix, outerX, outerY, 0).color(red, green, blue, alpha);
            buffer.vertex(matrix, innerX, innerY, 0).color(red, green, blue, alpha);
        }
        BufferRenderer.drawWithGlobalProgram(buffer.end());
    }

    private void setupRender() {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
    }

    private void endRender() {
        RenderSystem.disableBlend();
    }
}