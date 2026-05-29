package fun.nightvisuals.module.visuals;

import fun.nightvisuals.event.Event;
import fun.nightvisuals.event.impl.EventRenderPlayer;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.render.core.NVRenderSystem;
import fun.nightvisuals.render.color.EffectColorSampler;
import fun.nightvisuals.render.shapes.VolumetricShapeRenderer;
import fun.nightvisuals.settings.BooleanSetting;
import fun.nightvisuals.settings.ColorSetting;
import fun.nightvisuals.settings.NumberSetting;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import org.joml.Matrix4f;

import java.awt.Color;

@ModuleRegister(
        name = "ChinaHat",
        description = "Компактная шляпа",
        category = Module.Category.VISUALS
)
public class ChinaHat extends Module {

    public final BooleanSetting useGradient  = new BooleanSetting("Градиент", true);
    public final NumberSetting  size         = new NumberSetting("Размер",       0.45f, 0.2f, 1.0f, 0.01f);
    public final NumberSetting  yOffset      = new NumberSetting("Смещение Y",  -0.12f, -0.4f, 0.2f, 0.01f);
    public final ColorSetting   color1       = new ColorSetting("Цвет 1 (Верх)",    new Color(0, 255, 150).getRGB());
    public final ColorSetting   color2       = new ColorSetting("Цвет 2 (Тело)",    new Color(0, 150, 255).getRGB());
    public final ColorSetting   color3       = new ColorSetting("Цвет 3 (Обводка)", new Color(255, 0, 255).getRGB());

    public ChinaHat() {
        color2.setVisible(useGradient::get);
        addSettings(size, yOffset, useGradient, color1, color2, color3);
    }

    @Override
    public void onEvent(Event event) {
        if (!ConfigFetcher.getBool("chinaHat")) return;

        if (event instanceof EventRenderPlayer e) {
            if (e.getPlayer() == mc.player) handleRenderPlayer(e);
        }
    }

    private void handleRenderPlayer(EventRenderPlayer e) {
        if (mc.world == null || mc.player == null
                || mc.options.getPerspective().isFirstPerson()) return;

        PlayerEntity player    = e.getPlayer();
        MatrixStack  stack     = e.getMatrixStack();
        boolean      hasHelmet = !player.getEquippedStack(EquipmentSlot.HEAD).isEmpty();
        float        y         = (hasHelmet ? 0.06f : 0f) + yOffset.getFloat();

        int tipColor  = color1.getColor() | 0xFF000000;
        int baseColor = resolveBaseColor();

        NVRenderSystem.RenderState saved = NVRenderSystem.saveState();
        NVRenderSystem.begin3D(NVRenderSystem.BlendMode.NORMAL);
        stack.push();
        try {
            stack.translate(0, y, 0);
            float radius    = size.getFloat();
            float hatHeight = radius * 0.5f;
            Matrix4f matrix = stack.peek().getPositionMatrix();

            VolumetricShapeRenderer.drawCone(matrix, radius, hatHeight,
                    EffectColorSampler.red(tipColor),
                    EffectColorSampler.green(tipColor),
                    EffectColorSampler.blue(tipColor),
                    0.65f,
                    EffectColorSampler.red(baseColor),
                    EffectColorSampler.green(baseColor),
                    EffectColorSampler.blue(baseColor),
                    0.3f,
                    Tessellator.getInstance());
        } finally {
            stack.pop();
            NVRenderSystem.end();
            saved.restore();
        }
    }

    private int resolveBaseColor() {
        return (useGradient.get() ? color2.getColor() : color1.getColor()) | 0xFF000000;
    }
}