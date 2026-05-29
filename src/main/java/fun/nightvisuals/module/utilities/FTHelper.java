package fun.nightvisuals.module.utilities;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.event.Event;
import fun.nightvisuals.event.impl.EventRenderWorld;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.servers.ServerManager;
import fun.nightvisuals.settings.BooleanSetting;
import fun.nightvisuals.settings.ColorSetting;
import fun.nightvisuals.settings.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.awt.Color;
import java.util.List;

@ModuleRegister(name = "FTHelper", description = "Умные радиусы с детектом целей", category = Module.Category.UTILITIES)
public class FTHelper extends Module {
    private enum SpecialItemType {
        NONE, EYE, SUGAR, AURA, FREEZE, TRAP, PLAST
    }

    private enum PlastOrientation {
        VERTICAL, HORIZONTAL_UP, HORIZONTAL_DOWN
    }

    public final BooleanSetting showRadius = new BooleanSetting("Отображать радиусы", true);
    public final BooleanSetting showTrapRadius = createRadiusSetting("Показывать радиус трапок");
    public final BooleanSetting showPlastRadius = createRadiusSetting("Показывать радиус пластов");
    public final BooleanSetting dragonTrap = new BooleanSetting("Драконья трапка", false);
    public final NumberSetting lineWidth = new NumberSetting("Жирность линий", 2.5f, 0.5f, 5.0f, 0.5f);

    public final ColorSetting eyeColor = new ColorSetting("Цвет Дезориентации", new Color(255, 50, 50).getRGB());
    public final ColorSetting sugarColor = new ColorSetting("Цвет Явки/Смерча", new Color(255, 120, 50).getRGB());
    public final ColorSetting auraColor = new ColorSetting("Цвет Ауры", new Color(50, 255, 50).getRGB());
    public final ColorSetting freezeColor = new ColorSetting("Цвет Снежка", new Color(100, 200, 255).getRGB());
    public final ColorSetting trapColor = new ColorSetting("Цвет Трапок", new Color(255, 80, 140).getRGB());
    public final ColorSetting plastColor = new ColorSetting("Цвет Пластов", new Color(80, 170, 255).getRGB());
    public final ColorSetting targetColor = new ColorSetting("Цвет при цели", new Color(50, 255, 50).getRGB());
    public final BooleanSetting renderGradient = new BooleanSetting("Градиент", true);

    private float animation = 0f;
    private float lastAnimation = 0f;
    private float lastMaxRadius = 0f;
    private Color lastItemColor = Color.WHITE;
    private SpecialItemType lastItemType = SpecialItemType.NONE;

    private float trapAnimation = 0f;
    private float lastTrapAnimation = 0f;
    private float plastAnimation = 0f;
    private float lastPlastAnimation = 0f;

    private int trapCooldownTicks = 0;
    private int lastTrapCount = -1;
    private Vec3d trapPos = null;
    private boolean trapWasInHand = false;

    private int plastVertCooldownTicks = 0;
    private int plastHorizCooldownTicks = 0;
    private int lastPlastCount = -1;
    private Vec3d plastVertPos = null;
    private Vec3d plastHorizPos = null;
    private Direction plastVertDirection = null;
    private boolean plastWasInHand = false;

    public FTHelper() {
        addSettings(showRadius, showTrapRadius, showPlastRadius, dragonTrap, lineWidth,
                eyeColor, sugarColor, auraColor, freezeColor, trapColor, plastColor,
                targetColor, renderGradient);
    }

    @Override
    public void onEvent(Event event) {
        if (!ConfigFetcher.getBool("ftHelper")) return;
        if (ServerManager.shouldHide(this)) return;
        if (event instanceof EventRenderWorld e && showRadius.getValue()) {
            renderRadiusCircles(e.getMatrixStack(), e.getPartialTicks());
            renderTrapCube(e.getPartialTicks(), e.getCameraPos());
            renderPlastWall(e.getPartialTicks(), e.getCameraPos());
        }
    }

    @Override
    public void onTick() {
        if (mc.player == null) return;
        if (!ConfigFetcher.getBool("ftHelper")) return;
        if (ServerManager.shouldHide(this)) return;

        lastAnimation = animation;
        lastTrapAnimation = trapAnimation;
        lastPlastAnimation = plastAnimation;

        ItemStack stack = mc.player.getMainHandStack();
        String name = stack.getName().getString().toLowerCase();
        SpecialItemType itemType = detectSpecialItemType(stack, name);

        if (itemType != SpecialItemType.NONE) {
            updateLastItemParams(itemType);
            animation = Math.min(1f, animation + 0.15f);
        } else {
            lastItemType = SpecialItemType.NONE;
            animation = Math.max(0f, animation - 0.15f);
        }

        if (lastItemType == SpecialItemType.TRAP) {
            trapAnimation = Math.min(1f, trapAnimation + 0.1f);
        } else {
            trapAnimation = Math.max(0f, trapAnimation - 0.1f);
        }

        if (lastItemType == SpecialItemType.PLAST) {
            plastAnimation = Math.min(1f, plastAnimation + 0.1f);
        } else {
            plastAnimation = Math.max(0f, plastAnimation - 0.1f);
        }

        checkTrapUsage();
        checkPlastUsage();

        if (trapCooldownTicks > 0) trapCooldownTicks--;
        else trapPos = null;

        if (plastVertCooldownTicks > 0) plastVertCooldownTicks--;
        else plastVertPos = null;

        if (plastHorizCooldownTicks > 0) plastHorizCooldownTicks--;
        else plastHorizPos = null;
    }

    public void renderTrapTimer(DrawContext context) {
        if (!isEnabled()) return;
        if (trapCooldownTicks <= 0 && plastVertCooldownTicks <= 0 && plastHorizCooldownTicks <= 0) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        int screenWidth = mc.getWindow().getScaledWidth();
        int screenHeight = mc.getWindow().getScaledHeight();
        int color = 0xFF00E5FF;
        float y = screenHeight - 68;

        if (trapCooldownTicks > 0) {
            int seconds = trapCooldownTicks / 20;
            String text = "Трапка: " + seconds + "с";
            int textWidth = mc.textRenderer.getWidth(text);
            int x = (screenWidth - textWidth) / 2;
            context.drawTextWithShadow(mc.textRenderer, text, x, (int) y, color);
            y -= 12;
        }

        if (plastVertCooldownTicks > 0) {
            int seconds = plastVertCooldownTicks / 20;
            String text = "Пласт вертикальный: " + seconds + "с";
            int textWidth = mc.textRenderer.getWidth(text);
            int x = (screenWidth - textWidth) / 2;
            context.drawTextWithShadow(mc.textRenderer, text, x, (int) y, color);
            y -= 12;
        }

        if (plastHorizCooldownTicks > 0) {
            int seconds = plastHorizCooldownTicks / 20;
            String text = "Пласт горизонтальный: " + seconds + "с";
            int textWidth = mc.textRenderer.getWidth(text);
            int x = (screenWidth - textWidth) / 2;
            context.drawTextWithShadow(mc.textRenderer, text, x, (int) y, color);
        }
    }

    private void checkTrapUsage() {
        if (mc.player == null) return;

        boolean trapInHand = isTrapItem(mc.player.getMainHandStack());
        int currentCount = countItemsInInventory(true);

        if (lastTrapCount == -1) {
            lastTrapCount = currentCount;
            trapWasInHand = trapInHand;
            return;
        }

        if (trapWasInHand && currentCount < lastTrapCount) {
            trapPos = new Vec3d(
                    Math.floor(mc.player.getX()) + 0.5,
                    Math.floor(mc.player.getY()),
                    Math.floor(mc.player.getZ()) + 0.5
            );
            trapCooldownTicks = dragonTrap.get() ? 30 * 20 : 15 * 20;
        }

        lastTrapCount = currentCount;
        trapWasInHand = trapInHand;
    }

    private void checkPlastUsage() {
        if (mc.player == null) return;

        boolean plastInHand = isPlastItem(mc.player.getMainHandStack());
        int currentCount = countItemsInInventory(false);

        if (lastPlastCount == -1) {
            lastPlastCount = currentCount;
            plastWasInHand = plastInHand;
            return;
        }

        if (plastWasInHand && currentCount < lastPlastCount) {
            Vec3d pos = new Vec3d(
                    Math.floor(mc.player.getX()) + 0.5,
                    Math.floor(mc.player.getY()),
                    Math.floor(mc.player.getZ()) + 0.5
            );
            PlastOrientation orient = getPlastOrientation();

            if (orient == PlastOrientation.VERTICAL) {
                plastVertPos = pos;
                plastVertDirection = mc.player.getHorizontalFacing();
                plastVertCooldownTicks = 20 * 20;
            } else {
                plastHorizPos = pos;
                plastHorizCooldownTicks = 60 * 20;
            }
        }

        lastPlastCount = currentCount;
        plastWasInHand = plastInHand;
    }

    private PlastOrientation getPlastOrientation() {
        float pitch = mc.player.getPitch();
        if (pitch < -45) return PlastOrientation.HORIZONTAL_UP;
        if (pitch > 45) return PlastOrientation.HORIZONTAL_DOWN;
        return PlastOrientation.VERTICAL;
    }

    private int countItemsInInventory(boolean trap) {
        int count = 0;
        for (int i = 0; i < mc.player.getInventory().size(); i++) {
            ItemStack stack = mc.player.getInventory().getStack(i);
            if (trap ? isTrapItem(stack) : isPlastItem(stack)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private boolean isTrapItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        String name = stack.getName().getString().toLowerCase();
        return (name.contains("трапка") || name.contains("клетка"))
                && verifyLore(stack, "Нерушимая клетка");
    }

    private boolean isPlastItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        String name = stack.getName().getString().toLowerCase();
        return (name.contains("пласт") || name.contains("стена"))
                && verifyLore(stack, "Нерушимая стена");
    }

    private int getSize() {
        return dragonTrap.get() ? 7 : 5;
    }

    private void renderTrapCube(float partialTicks, Vec3d cameraPos) {
        if (!showTrapRadius.getValue()) return;

        float anim = MathHelper.lerp(partialTicks, lastTrapAnimation, trapAnimation);
        if (anim <= 0) return;

        int size = getSize();
        float half = size / 2f;
        float height = size;
        Color color = trapColor.getJavaColor();

        if (lastItemType == SpecialItemType.TRAP) {
            double px = Math.floor(mc.player.getX()) + 0.5;
            double py = Math.floor(mc.player.getY());
            double pz = Math.floor(mc.player.getZ()) + 0.5;
            MatrixStack matrices = new MatrixStack();
            matrices.translate(px - cameraPos.x, py - cameraPos.y, pz - cameraPos.z);
            drawSimpleCube(matrices.peek().getPositionMatrix(), half, height, color, anim);
        }
    }

    private void drawSimpleCube(Matrix4f model, float half, float height, Color color, float anim) {
        RenderSystem.enableBlend();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        float r = color.getRed() / 255f;
        float g = color.getGreen() / 255f;
        float b = color.getBlue() / 255f;

        float pulse = (float) (Math.sin(System.currentTimeMillis() / 500.0) * 0.15 + 0.85);
        float lineR = Math.min(1f, r * 1.3f) * pulse;
        float lineG = Math.min(1f, g * 1.3f) * pulse;
        float lineB = Math.min(1f, b * 1.3f) * pulse;

        float fillAlpha = 0.10f * anim;
        float fillAlphaTop = 0.05f * anim;
        float lineAlphaBottom = 1.0f * anim;
        float lineAlphaTop = 0.7f * anim;
        float lineAlphaVert = 0.4f * anim;

        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        buf.vertex(model, -half, 0, -half).color(r, g, b, fillAlpha);
        buf.vertex(model, half, 0, -half).color(r, g, b, fillAlpha);
        buf.vertex(model, half, height, -half).color(r, g, b, fillAlphaTop);
        buf.vertex(model, -half, height, -half).color(r, g, b, fillAlphaTop);

        buf.vertex(model, -half, 0, half).color(r, g, b, fillAlpha);
        buf.vertex(model, -half, height, half).color(r, g, b, fillAlphaTop);
        buf.vertex(model, half, height, half).color(r, g, b, fillAlphaTop);
        buf.vertex(model, half, 0, half).color(r, g, b, fillAlpha);

        buf.vertex(model, -half, 0, -half).color(r, g, b, fillAlpha);
        buf.vertex(model, -half, height, -half).color(r, g, b, fillAlphaTop);
        buf.vertex(model, -half, height, half).color(r, g, b, fillAlphaTop);
        buf.vertex(model, -half, 0, half).color(r, g, b, fillAlpha);

        buf.vertex(model, half, 0, -half).color(r, g, b, fillAlpha);
        buf.vertex(model, half, 0, half).color(r, g, b, fillAlpha);
        buf.vertex(model, half, height, half).color(r, g, b, fillAlphaTop);
        buf.vertex(model, half, height, -half).color(r, g, b, fillAlphaTop);

        buf.vertex(model, -half, height, -half).color(r, g, b, fillAlphaTop);
        buf.vertex(model, -half, height, half).color(r, g, b, fillAlphaTop);
        buf.vertex(model, half, height, half).color(r, g, b, fillAlphaTop);
        buf.vertex(model, half, height, -half).color(r, g, b, fillAlphaTop);
        BufferRenderer.drawWithGlobalProgram(buf.end());

        RenderSystem.lineWidth(lineWidth.getFloat());
        buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        buf.vertex(model, -half, 0, -half).color(lineR, lineG, lineB, lineAlphaBottom);
        buf.vertex(model, half, 0, -half).color(lineR, lineG, lineB, lineAlphaBottom);
        buf.vertex(model, half, 0, -half).color(lineR, lineG, lineB, lineAlphaBottom);
        buf.vertex(model, half, 0, half).color(lineR, lineG, lineB, lineAlphaBottom);
        buf.vertex(model, half, 0, half).color(lineR, lineG, lineB, lineAlphaBottom);
        buf.vertex(model, -half, 0, half).color(lineR, lineG, lineB, lineAlphaBottom);
        buf.vertex(model, -half, 0, half).color(lineR, lineG, lineB, lineAlphaBottom);
        buf.vertex(model, -half, 0, -half).color(lineR, lineG, lineB, lineAlphaBottom);

        buf.vertex(model, -half, height, -half).color(lineR, lineG, lineB, lineAlphaTop);
        buf.vertex(model, half, height, -half).color(lineR, lineG, lineB, lineAlphaTop);
        buf.vertex(model, half, height, -half).color(lineR, lineG, lineB, lineAlphaTop);
        buf.vertex(model, half, height, half).color(lineR, lineG, lineB, lineAlphaTop);
        buf.vertex(model, half, height, half).color(lineR, lineG, lineB, lineAlphaTop);
        buf.vertex(model, -half, height, half).color(lineR, lineG, lineB, lineAlphaTop);
        buf.vertex(model, -half, height, half).color(lineR, lineG, lineB, lineAlphaTop);
        buf.vertex(model, -half, height, -half).color(lineR, lineG, lineB, lineAlphaTop);

        buf.vertex(model, -half, 0, -half).color(lineR, lineG, lineB, lineAlphaBottom);
        buf.vertex(model, -half, height, -half).color(lineR, lineG, lineB, lineAlphaVert);
        buf.vertex(model, half, 0, -half).color(lineR, lineG, lineB, lineAlphaBottom);
        buf.vertex(model, half, height, -half).color(lineR, lineG, lineB, lineAlphaVert);
        buf.vertex(model, half, 0, half).color(lineR, lineG, lineB, lineAlphaBottom);
        buf.vertex(model, half, height, half).color(lineR, lineG, lineB, lineAlphaVert);
        buf.vertex(model, -half, 0, half).color(lineR, lineG, lineB, lineAlphaBottom);
        buf.vertex(model, -half, height, half).color(lineR, lineG, lineB, lineAlphaVert);
        BufferRenderer.drawWithGlobalProgram(buf.end());

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private void renderPlastWall(float partialTicks, Vec3d cameraPos) {
        if (!showPlastRadius.getValue()) return;

        float anim = MathHelper.lerp(partialTicks, lastPlastAnimation, plastAnimation);
        if (anim <= 0) return;

        int size = getSize();
        Color color = plastColor.getJavaColor();

        if (lastItemType == SpecialItemType.PLAST) {
            double px = Math.floor(mc.player.getX()) + 0.5;
            double py = Math.floor(mc.player.getY());
            double pz = Math.floor(mc.player.getZ()) + 0.5;
            Direction dir = mc.player.getHorizontalFacing();
            PlastOrientation orient = getPlastOrientation();
            MatrixStack matrices = new MatrixStack();
            matrices.translate(px - cameraPos.x, py - cameraPos.y, pz - cameraPos.z);
            drawPlast(matrices.peek().getPositionMatrix(), size, dir, orient, color, anim);
        }
    }

    private void drawPlast(Matrix4f model, int size, Direction dir, PlastOrientation orient, Color color, float anim) {
        if (orient == PlastOrientation.VERTICAL) {
            drawVerticalWall(model, size, dir, color, anim);
        } else {
            drawHorizontalWall(model, size, orient, color, anim);
        }
    }

    private void drawVerticalWall(Matrix4f model, int size, Direction dir, Color color, float anim) {
        RenderSystem.enableBlend();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        float r = color.getRed() / 255f;
        float g = color.getGreen() / 255f;
        float b = color.getBlue() / 255f;

        float pulse = (float) (Math.sin(System.currentTimeMillis() / 500.0) * 0.15 + 0.85);
        float lineR = Math.min(1f, r * 1.3f) * pulse;
        float lineG = Math.min(1f, g * 1.3f) * pulse;
        float lineB = Math.min(1f, b * 1.3f) * pulse;

        float half = size / 2f;
        float height = size;
        float offset = 2f;

        float x0, z0, x1, z1;
        switch (dir) {
            case NORTH -> { x0 = -half; x1 = half; z0 = -offset; z1 = -offset; }
            case SOUTH -> { x0 = -half; x1 = half; z0 = offset; z1 = offset; }
            case WEST -> { x0 = -offset; x1 = -offset; z0 = -half; z1 = half; }
            case EAST -> { x0 = offset; x1 = offset; z0 = -half; z1 = half; }
            default -> { x0 = -half; x1 = half; z0 = -offset; z1 = -offset; }
        }

        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        buf.vertex(model, x0, 0, z0).color(r, g, b, 0.12f * anim);
        buf.vertex(model, x1, 0, z1).color(r, g, b, 0.12f * anim);
        buf.vertex(model, x1, height, z1).color(r, g, b, 0.04f * anim);
        buf.vertex(model, x0, height, z0).color(r, g, b, 0.04f * anim);
        BufferRenderer.drawWithGlobalProgram(buf.end());

        RenderSystem.lineWidth(lineWidth.getFloat());
        buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        buf.vertex(model, x0, 0, z0).color(lineR, lineG, lineB, 1.0f * anim);
        buf.vertex(model, x1, 0, z1).color(lineR, lineG, lineB, 1.0f * anim);
        buf.vertex(model, x0, height, z0).color(lineR, lineG, lineB, 0.6f * anim);
        buf.vertex(model, x1, height, z1).color(lineR, lineG, lineB, 0.6f * anim);
        buf.vertex(model, x0, 0, z0).color(lineR, lineG, lineB, 1.0f * anim);
        buf.vertex(model, x0, height, z0).color(lineR, lineG, lineB, 0.4f * anim);
        buf.vertex(model, x1, 0, z1).color(lineR, lineG, lineB, 1.0f * anim);
        buf.vertex(model, x1, height, z1).color(lineR, lineG, lineB, 0.4f * anim);
        BufferRenderer.drawWithGlobalProgram(buf.end());

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private void drawHorizontalWall(Matrix4f model, int size, PlastOrientation orient, Color color, float anim) {
        RenderSystem.enableBlend();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        float r = color.getRed() / 255f;
        float g = color.getGreen() / 255f;
        float b = color.getBlue() / 255f;

        float pulse = (float) (Math.sin(System.currentTimeMillis() / 500.0) * 0.15 + 0.85);
        float lineR = Math.min(1f, r * 1.3f) * pulse;
        float lineG = Math.min(1f, g * 1.3f) * pulse;
        float lineB = Math.min(1f, b * 1.3f) * pulse;

        float half = size / 2f;
        float yOffset = (orient == PlastOrientation.HORIZONTAL_UP) ? 2f : -2f;

        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        buf.vertex(model, -half, yOffset, -half).color(r, g, b, 0.10f * anim);
        buf.vertex(model, half, yOffset, -half).color(r, g, b, 0.10f * anim);
        buf.vertex(model, half, yOffset, half).color(r, g, b, 0.10f * anim);
        buf.vertex(model, -half, yOffset, half).color(r, g, b, 0.10f * anim);
        BufferRenderer.drawWithGlobalProgram(buf.end());

        RenderSystem.lineWidth(lineWidth.getFloat());
        buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        buf.vertex(model, -half, yOffset, -half).color(lineR, lineG, lineB, 0.9f * anim);
        buf.vertex(model, half, yOffset, -half).color(lineR, lineG, lineB, 0.9f * anim);
        buf.vertex(model, half, yOffset, -half).color(lineR, lineG, lineB, 0.9f * anim);
        buf.vertex(model, half, yOffset, half).color(lineR, lineG, lineB, 0.9f * anim);
        buf.vertex(model, half, yOffset, half).color(lineR, lineG, lineB, 0.9f * anim);
        buf.vertex(model, -half, yOffset, half).color(lineR, lineG, lineB, 0.9f * anim);
        buf.vertex(model, -half, yOffset, half).color(lineR, lineG, lineB, 0.9f * anim);
        buf.vertex(model, -half, yOffset, -half).color(lineR, lineG, lineB, 0.9f * anim);
        BufferRenderer.drawWithGlobalProgram(buf.end());

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private BooleanSetting createRadiusSetting(String name) {
        BooleanSetting setting = new BooleanSetting(name, true);
        setting.setVisible(() -> showRadius.getValue());
        return setting;
    }

    private SpecialItemType detectSpecialItemType(ItemStack stack, String name) {
        if (matchesSpecial(stack, name, new String[]{"дезориентац"}, new String[]{"Звуковая волна"})) return SpecialItemType.EYE;
        if (matchesSpecial(stack, name, new String[]{"явн"}, new String[]{"Световая вспышка"})
                || matchesSpecial(stack, name, new String[]{"смерч"}, new String[]{"Огненная волна"})) return SpecialItemType.SUGAR;
        if (matchesSpecial(stack, name, new String[]{"божья"}, new String[]{"Божественная аура"})) return SpecialItemType.AURA;
        if (matchesSpecial(stack, name, new String[]{"заморозк"}, new String[]{"Ледяная сфера"})) return SpecialItemType.FREEZE;
        if (matchesSpecial(stack, name, new String[]{"трапка", "клетка"}, new String[]{"Нерушимая клетка"})) return SpecialItemType.TRAP;
        if (matchesSpecial(stack, name, new String[]{"пласт", "стена"}, new String[]{"Нерушимая стена"})) return SpecialItemType.PLAST;
        return SpecialItemType.NONE;
    }

    private boolean matchesSpecial(ItemStack stack, String name, String[] nameKeys, String[] loreKeys) {
        for (String nameKey : nameKeys) {
            if (name.contains(nameKey)) return true;
        }
        for (String loreKey : loreKeys) {
            if (verifyLore(stack, loreKey)) return true;
        }
        return false;
    }

    private void updateLastItemParams(SpecialItemType itemType) {
        lastItemType = itemType;
        switch (itemType) {
            case EYE -> { lastMaxRadius = 10f; lastItemColor = eyeColor.getJavaColor(); }
            case SUGAR -> { lastMaxRadius = 10f; lastItemColor = sugarColor.getJavaColor(); }
            case AURA -> { lastMaxRadius = 2f; lastItemColor = auraColor.getJavaColor(); }
            case FREEZE -> { lastMaxRadius = 7f; lastItemColor = freezeColor.getJavaColor(); }
            case TRAP -> { lastMaxRadius = getSize() / 2f; lastItemColor = trapColor.getJavaColor(); }
            case PLAST -> { lastMaxRadius = getSize() / 2f; lastItemColor = plastColor.getJavaColor(); }
            default -> { lastMaxRadius = 0f; lastItemColor = Color.WHITE; }
        }
    }

    private boolean isCurrentRadiusAllowed() {
        if (lastItemType == SpecialItemType.TRAP) return showTrapRadius.getValue();
        if (lastItemType == SpecialItemType.PLAST) return showPlastRadius.getValue();
        return true;
    }

    private void renderRadiusCircles(MatrixStack matrices, float partialTicks) {
        if (mc.player == null || mc.world == null || lastMaxRadius <= 0) return;
        if (!isCurrentRadiusAllowed()) return;
        if (lastItemType == SpecialItemType.TRAP || lastItemType == SpecialItemType.PLAST) return;

        float renderAnim = MathHelper.lerp(partialTicks, lastAnimation, animation);
        if (renderAnim <= 0) return;

        Vec3d cam = mc.gameRenderer.getCamera().getPos();
        double px = MathHelper.lerp(partialTicks, mc.player.prevX, mc.player.getX());
        double py = MathHelper.lerp(partialTicks, mc.player.prevY, mc.player.getY());
        double pz = MathHelper.lerp(partialTicks, mc.player.prevZ, mc.player.getZ());

        boolean targetInRange = false;
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player || p.isInvisible() || !p.isAlive()) continue;
            if (mc.player.distanceTo(p) <= lastMaxRadius && Math.abs(p.getY() - py) <= 5) {
                targetInRange = true;
                break;
            }
        }

        Color finalColor = targetInRange ? targetColor.getJavaColor() : lastItemColor;
        float currentRadius = lastMaxRadius * renderAnim;
        float currentAlpha = (targetInRange ? 0.45f : 0.15f) * renderAnim;

        matrices.push();
        matrices.translate(px - cam.x, py - cam.y + 0.05, pz - cam.z);
        drawCircle(matrices.peek().getPositionMatrix(), currentRadius, finalColor, currentAlpha, renderAnim);
        matrices.pop();
    }

    private void drawCircle(Matrix4f model, float rad, Color color, float alpha, float lineAlpha) {
        int segments = 60;
        float red = color.getRed() / 255f;
        float green = color.getGreen() / 255f;
        float blue = color.getBlue() / 255f;

        RenderSystem.enableBlend();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        buffer.vertex(model, 0, 0, 0).color(red, green, blue, alpha);
        for (int i = 0; i <= segments; i++) {
            float angle = (float) (i * Math.PI * 2.0 / segments);
            float vertexAlpha = renderGradient.getValue() ? 0f : alpha;
            buffer.vertex(model, MathHelper.cos(angle) * rad, 0, MathHelper.sin(angle) * rad)
                    .color(red, green, blue, vertexAlpha);
        }
        BufferRenderer.drawWithGlobalProgram(buffer.end());

        RenderSystem.lineWidth(lineWidth.getFloat());
        buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINE_STRIP, VertexFormats.POSITION_COLOR);
        for (int i = 0; i <= segments; i++) {
            float angle = (float) (i * Math.PI * 2.0 / segments);
            buffer.vertex(model, MathHelper.cos(angle) * rad, 0, MathHelper.sin(angle) * rad)
                    .color(red, green, blue, lineAlpha);
        }
        BufferRenderer.drawWithGlobalProgram(buffer.end());

        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private boolean verifyLore(ItemStack stack, String key) {
        if (stack.isEmpty()) return false;
        LoreComponent loreComponent = stack.get(DataComponentTypes.LORE);
        if (loreComponent == null) return false;

        List<Text> lines = loreComponent.lines();
        for (Text line : lines) {
            if (line.getString().toLowerCase().contains(key.toLowerCase())) {
                return true;
            }
        }
        return false;
    }
}
