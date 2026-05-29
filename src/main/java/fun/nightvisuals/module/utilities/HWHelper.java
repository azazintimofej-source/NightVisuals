package fun.nightvisuals.module.utilities;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.event.Event;
import fun.nightvisuals.event.impl.EventRenderWorld;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.notifications.NotificationManager;
import fun.nightvisuals.servers.ips.HolyWorldIPS;
import fun.nightvisuals.settings.BooleanSetting;
import fun.nightvisuals.settings.ColorSetting;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.network.ServerInfo;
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

@ModuleRegister(name = "HWHelper", description = "Хелпер для HolyWorld", category = Module.Category.UTILITIES)
public class HWHelper extends Module {
    private static final long SNOWBALL_COOLDOWN_MS = 30_000L;
    private static final float EXPLOSIVE_TRAP_RADIUS = 3.0f;
    private static final float NORMAL_TRAP_RADIUS = 3.0f;
    private static final float STUN_RADIUS = 15.0f;

    private final BooleanSetting showRadius = new BooleanSetting("Отображать радиусы", true);
    private final ColorSetting stunColor = new ColorSetting("Цвет стана", new Color(130, 170, 255).getRGB());
    private final ColorSetting normalTrapColor = new ColorSetting("Цвет трапки", new Color(210, 120, 255).getRGB());
    private final ColorSetting explosiveTrapColor = new ColorSetting("Цвет взрывной трапки", new Color(255, 80, 80).getRGB());

    private long snowCooldownEndAt;
    private boolean useKeyWasPressed;

    public HWHelper() {
        stunColor.setVisible(() -> showRadius.get());
        normalTrapColor.setVisible(() -> showRadius.get());
        explosiveTrapColor.setVisible(() -> showRadius.get());
        addSettings(showRadius, stunColor, normalTrapColor, explosiveTrapColor);
    }

    @Override
    public void onEvent(Event event) {
        if (event instanceof EventRenderWorld renderWorld) {
            renderRadius(renderWorld.getPartialTicks());
        }
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.world == null) return;
        if (!isOnHolyWorld()) return;

        boolean useKeyPressed = mc.options.useKey.isPressed();
        if (useKeyPressed && !useKeyWasPressed && isSnowballSelected()) {
            long now = System.currentTimeMillis();
            if (snowCooldownEndAt <= now) {
                snowCooldownEndAt = now + SNOWBALL_COOLDOWN_MS;
                NotificationManager.show("HWHelper", "Ком снега: КД 30s", NotificationManager.Type.INFO);
            }
        }
        useKeyWasPressed = useKeyPressed;
    }

    @Override
    public void onDisable() {
        useKeyWasPressed = false;
        snowCooldownEndAt = 0L;
    }

    private void renderRadius(float partialTicks) {
        if (!showRadius.getValue() || mc.player == null || mc.world == null || !isOnHolyWorld()) return;

        float radius = 0.0f;
        Color color = null;

        if (isNormalTrapSelected()) {
            radius = NORMAL_TRAP_RADIUS;
            color = normalTrapColor.getJavaColor();
        } else if (isExplosiveTrapSelected()) {
            radius = EXPLOSIVE_TRAP_RADIUS;
            color = explosiveTrapColor.getJavaColor();
        } else if (isStunSelected()) {
            radius = STUN_RADIUS;
            color = stunColor.getJavaColor();
        }

        if (radius <= 0.0f || color == null) return;

        Vec3d cam = mc.gameRenderer.getCamera().getPos();
        double px = MathHelper.lerp(partialTicks, mc.player.prevX, mc.player.getX());
        double py = MathHelper.lerp(partialTicks, mc.player.prevY, mc.player.getY());
        double pz = MathHelper.lerp(partialTicks, mc.player.prevZ, mc.player.getZ());

        net.minecraft.client.util.math.MatrixStack matrices = new net.minecraft.client.util.math.MatrixStack();
        matrices.translate(px - cam.x, py - cam.y + 0.05, pz - cam.z);
        drawCircle(matrices.peek().getPositionMatrix(), radius, color, 0.15f, 0.9f);
    }

    private void drawCircle(Matrix4f model, float radius, Color color, float alpha, float lineAlpha) {
        RenderSystem.enableBlend();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        float r = color.getRed() / 255f;
        float g = color.getGreen() / 255f;
        float b = color.getBlue() / 255f;

        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        buf.vertex(model, 0, 0, 0).color(r, g, b, alpha);
        for (int i = 0; i <= 60; i++) {
            float angle = (float) (i * Math.PI * 2 / 60);
            buf.vertex(model, MathHelper.cos(angle) * radius, 0, MathHelper.sin(angle) * radius).color(r, g, b, 0);
        }
        BufferRenderer.drawWithGlobalProgram(buf.end());

        RenderSystem.lineWidth(2.5f);
        buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINE_STRIP, VertexFormats.POSITION_COLOR);
        for (int i = 0; i <= 60; i++) {
            float angle = (float) (i * Math.PI * 2 / 60);
            buf.vertex(model, MathHelper.cos(angle) * radius, 0, MathHelper.sin(angle) * radius).color(r, g, b, lineAlpha);
        }
        BufferRenderer.drawWithGlobalProgram(buf.end());

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private boolean isSnowballSelected() {
        return matchesSnowItem(mc.player.getMainHandStack()) || matchesSnowItem(mc.player.getOffHandStack());
    }

    private boolean isExplosiveTrapSelected() {
        return matchesExplosiveTrap(mc.player.getMainHandStack()) || matchesExplosiveTrap(mc.player.getOffHandStack());
    }

    private boolean isNormalTrapSelected() {
        return matchesNormalTrap(mc.player.getMainHandStack()) || matchesNormalTrap(mc.player.getOffHandStack());
    }

    private boolean isStunSelected() {
        return matchesStun(mc.player.getMainHandStack()) || matchesStun(mc.player.getOffHandStack());
    }

    private boolean matchesSnowItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        String name = stack.getName().getString().toLowerCase(Locale.ROOT);
        return name.contains("ком снега") && verifyLore(stack, "можно использовать раз в 30 секунд");
    }

    private boolean matchesExplosiveTrap(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        String name = stack.getName().getString().toLowerCase(Locale.ROOT);
        return name.contains("взрывная трапка") && verifyLore(stack, "в радиусе 3 блоков");
    }

    private boolean matchesNormalTrap(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        String name = stack.getName().getString().toLowerCase(Locale.ROOT);
        return name.contains("трапка") && !name.contains("взрывная") && verifyLore(stack, "создаёт коробку в месте активации");
    }

    private boolean matchesStun(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        String name = stack.getName().getString().toLowerCase(Locale.ROOT);
        return name.contains("стан") && verifyLore(stack, "создает куб (30x30x30)");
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

    private boolean isOnHolyWorld() {
        if (mc.isInSingleplayer()) return false;
        ServerInfo data = mc.getCurrentServerEntry();
        if (data == null || data.address == null) return false;
        String currentIp = data.address.toLowerCase(Locale.ROOT);
        return HolyWorldIPS.HOSTS.stream().anyMatch(currentIp::contains);
    }
}