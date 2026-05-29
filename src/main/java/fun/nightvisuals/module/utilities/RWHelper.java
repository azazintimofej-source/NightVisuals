package fun.nightvisuals.module.utilities;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.event.Event;
import fun.nightvisuals.event.impl.EventRenderWorld;
import fun.nightvisuals.event.impl.EventTick;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.servers.ServerManager;
import fun.nightvisuals.settings.BooleanSetting;
import fun.nightvisuals.settings.ColorSetting;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.render.*;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.awt.Color;
import java.util.List;
import java.util.Locale;

@ModuleRegister(name = "RWHelper", description = "Хелпер для ReallyWorld", category = Module.Category.UTILITIES)
public class RWHelper extends Module {
    private static final float TRAP_RADIUS = 7.0f;
    private static final float TRAP_HEIGHT = 5.0f;

    private final BooleanSetting closeMenu = new BooleanSetting("Закрывать меню", true);
    private final BooleanSetting showRadius = new BooleanSetting("Отображать радиус", true);
    private final ColorSetting trapColor = new ColorSetting("Цвет ловушки", new Color(190, 90, 255).getRGB());

    private boolean firstMenuClosed = false;

    public RWHelper() {
        trapColor.setVisible(() -> showRadius.get());
        addSettings(closeMenu, showRadius, trapColor);
    }

    @Override
    public void onEnable() {
        firstMenuClosed = false;
    }

    @Override
    public void onEvent(Event event) {
        if (ServerManager.shouldHide(this) || mc.player == null) return;

        if (event instanceof EventTick) {
            checkWindow();
        } else if (event instanceof EventRenderWorld renderWorld) {
            renderTrapRadius(renderWorld.getPartialTicks(), renderWorld.getCameraPos());
        }
    }

    private void checkWindow() {
        if (!closeMenu.get()) return;
        if (firstMenuClosed) return;
        if (!(mc.currentScreen instanceof HandledScreen<?> screen)) return;

        String title = screen.getTitle().getString();
        if (title != null && title.contains("Меню")) {
            mc.player.closeHandledScreen();
            mc.setScreen(null);
            firstMenuClosed = true;
        }
    }

    private void renderTrapRadius(float partialTicks, Vec3d cameraPos) {
        if (!showRadius.get()) return;
        if (!isTrapSelected()) return;

        double px = MathHelper.lerp(partialTicks, mc.player.prevX, mc.player.getX());
        double py = MathHelper.lerp(partialTicks, mc.player.prevY, mc.player.getY());
        double pz = MathHelper.lerp(partialTicks, mc.player.prevZ, mc.player.getZ());

        net.minecraft.client.util.math.MatrixStack matrices = new net.minecraft.client.util.math.MatrixStack();
        matrices.translate(px - cameraPos.x, py - cameraPos.y + 0.02, pz - cameraPos.z);
        drawTrapZone(matrices.peek().getPositionMatrix(), TRAP_RADIUS, TRAP_HEIGHT, trapColor.getJavaColor());
    }

    private void drawTrapZone(Matrix4f model, float radius, float height, Color color) {
        RenderSystem.enableBlend();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        float r = color.getRed() / 255f;
        float g = color.getGreen() / 255f;
        float b = color.getBlue() / 255f;

        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);

        buf.vertex(model, -radius, 0, -radius).color(r, g, b, 0.18f);
        buf.vertex(model, radius, 0, -radius).color(r, g, b, 0.18f);
        buf.vertex(model, radius, height, -radius).color(r, g, b, 0.05f);
        buf.vertex(model, -radius, height, -radius).color(r, g, b, 0.05f);
        buf.vertex(model, -radius, 0, radius).color(r, g, b, 0.18f);
        buf.vertex(model, -radius, height, radius).color(r, g, b, 0.05f);
        buf.vertex(model, radius, height, radius).color(r, g, b, 0.05f);
        buf.vertex(model, radius, 0, radius).color(r, g, b, 0.18f);
        buf.vertex(model, -radius, 0, -radius).color(r, g, b, 0.18f);
        buf.vertex(model, -radius, height, -radius).color(r, g, b, 0.05f);
        buf.vertex(model, -radius, height, radius).color(r, g, b, 0.05f);
        buf.vertex(model, -radius, 0, radius).color(r, g, b, 0.18f);
        buf.vertex(model, radius, 0, -radius).color(r, g, b, 0.18f);
        buf.vertex(model, radius, 0, radius).color(r, g, b, 0.18f);
        buf.vertex(model, radius, height, radius).color(r, g, b, 0.05f);
        buf.vertex(model, radius, height, -radius).color(r, g, b, 0.05f);

        BufferRenderer.drawWithGlobalProgram(buf.end());

        RenderSystem.lineWidth(2.3f);
        buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINE_STRIP, VertexFormats.POSITION_COLOR);
        buf.vertex(model, -radius, 0, -radius).color(r, g, b, 0.95f);
        buf.vertex(model, radius, 0, -radius).color(r, g, b, 0.95f);
        buf.vertex(model, radius, 0, radius).color(r, g, b, 0.95f);
        buf.vertex(model, -radius, 0, radius).color(r, g, b, 0.95f);
        buf.vertex(model, -radius, 0, -radius).color(r, g, b, 0.95f);
        BufferRenderer.drawWithGlobalProgram(buf.end());

        buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINE_STRIP, VertexFormats.POSITION_COLOR);
        buf.vertex(model, -radius, height, -radius).color(r, g, b, 0.55f);
        buf.vertex(model, radius, height, -radius).color(r, g, b, 0.55f);
        buf.vertex(model, radius, height, radius).color(r, g, b, 0.55f);
        buf.vertex(model, -radius, height, radius).color(r, g, b, 0.55f);
        buf.vertex(model, -radius, height, -radius).color(r, g, b, 0.55f);
        BufferRenderer.drawWithGlobalProgram(buf.end());

        buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        buf.vertex(model, -radius, 0, -radius).color(r, g, b, 0.55f);
        buf.vertex(model, -radius, height, -radius).color(r, g, b, 0.20f);
        buf.vertex(model, radius, 0, -radius).color(r, g, b, 0.55f);
        buf.vertex(model, radius, height, -radius).color(r, g, b, 0.20f);
        buf.vertex(model, radius, 0, radius).color(r, g, b, 0.55f);
        buf.vertex(model, radius, height, radius).color(r, g, b, 0.20f);
        buf.vertex(model, -radius, 0, radius).color(r, g, b, 0.55f);
        buf.vertex(model, -radius, height, radius).color(r, g, b, 0.20f);
        BufferRenderer.drawWithGlobalProgram(buf.end());

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private boolean isTrapSelected() {
        return matchesTrap(mc.player.getMainHandStack()) || matchesTrap(mc.player.getOffHandStack());
    }

    private boolean matchesTrap(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        String name = stack.getName().getString().toLowerCase(Locale.ROOT);
        return name.contains("ловушка") && verifyLore(stack, "ставит ловушку вокруг игрока");
    }

    private boolean verifyLore(ItemStack stack, String key) {
        if (stack.isEmpty()) return false;
        LoreComponent loreComponent = stack.get(DataComponentTypes.LORE);
        if (loreComponent == null) return false;

        String lowerKey = key.toLowerCase(Locale.ROOT);
        List<Text> lines = loreComponent.lines();
        for (Text line : lines) {
            if (line.getString().toLowerCase(Locale.ROOT).contains(lowerKey)) {
                return true;
            }
        }
        return false;
    }
}