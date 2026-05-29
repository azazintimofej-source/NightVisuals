package fun.nightvisuals.module.visuals;

import fun.nightvisuals.event.Event;
import fun.nightvisuals.event.impl.EventRender3D;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.render.effects.predictions.PredictionsRenderer;
import fun.nightvisuals.render.effects.predictions.PredictionsSimulator;
import fun.nightvisuals.servers.ServerManager;
import fun.nightvisuals.settings.BooleanSetting;
import fun.nightvisuals.settings.ColorSetting;
import fun.nightvisuals.settings.ModeSetting;
import fun.nightvisuals.settings.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.*;
import net.minecraft.util.Hand;

import java.awt.Color;

@ModuleRegister(
        name = "Predictions",
        description = "Траектория снарядов",
        category = Module.Category.VISUALS
)
public class Predictions extends Module {

    public final BooleanSetting drawPath     = new BooleanSetting("Линия предсказания", true);
    public final BooleanSetting customTrail  = new BooleanSetting("Кастомный трейл", true);
    public final ModeSetting    trailStyle   = new ModeSetting("Стиль трейла", "Снежный",
            "Призраки", "Кристаллы", "Треугольники", "Снежный");
    public final NumberSetting  particleSize = new NumberSetting("Размер партиклов", 0.4f, 0.1f, 3.0f, 0.1f);
    public final NumberSetting  particleGap  = new NumberSetting("Отступ", 0.15f, 0.05f, 5.0f, 0.05f);
    public final NumberSetting  trailLength  = new NumberSetting("Длина трейла",     1.8f, 0.5f, 5.0f, 0.1f);
    public final BooleanSetting drawArrows   = new BooleanSetting("Стрелы",           true);
    public final BooleanSetting drawPearls   = new BooleanSetting("Жемчуг Эндера",    true);
    public final BooleanSetting drawTridents = new BooleanSetting("Трезубцы",         true);
    public final BooleanSetting drawPotions  = new BooleanSetting("Зелья",            true);
    public final BooleanSetting drawOthers   = new BooleanSetting("Снежки/Яйца",      true);
    public final ColorSetting   color        = new ColorSetting("Цвет (начало)",  new Color(0, 255, 150).getRGB());
    public final BooleanSetting useGradient  = new BooleanSetting("Градиент",     true);
    public final ColorSetting   color2       = new ColorSetting("Цвет (конец)",   new Color(0, 120, 255).getRGB());

    public Predictions() {
        trailStyle.setVisible(customTrail::get);
        particleSize.setVisible(customTrail::get);
        particleGap.setVisible(() -> customTrail.get() && !trailStyle.is("Призраки"));
        trailLength.setVisible(customTrail::get);
        color.setVisible(() -> drawPath.get() || customTrail.get());
        useGradient.setVisible(() -> drawPath.get() || customTrail.get());
        color2.setVisible(() -> useGradient.get() && (drawPath.get() || customTrail.get()));
        drawArrows.setVisible(() -> drawPath.get() || customTrail.get());
        drawPearls.setVisible(() -> drawPath.get() || customTrail.get());
        drawTridents.setVisible(() -> drawPath.get() || customTrail.get());
        drawPotions.setVisible(() -> drawPath.get() || customTrail.get());
        drawOthers.setVisible(() -> drawPath.get() || customTrail.get());

        addSettings(drawPath, customTrail, trailStyle, particleSize, particleGap, trailLength,
                useGradient, color, color2,
                drawArrows, drawPearls, drawTridents, drawPotions, drawOthers);
    }

    @Override
    public void onEvent(Event event) {
        if (!ConfigFetcher.getBool("predictions")) return;
        if (ServerManager.shouldHide(this)) return;
        if (event instanceof EventRender3D e) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.world == null || mc.gameRenderer == null) return;

            if (customTrail.get()) {
                PredictionsRenderer.renderTrails(this, mc, e.getPartialTicks(), e.isFirstPerson());
            }

            if (drawPath.get()) {
                PredictionsSimulator.renderForHand(mc, this, Hand.MAIN_HAND, e.getPartialTicks());
                PredictionsSimulator.renderForHand(mc, this, Hand.OFF_HAND,  e.getPartialTicks());
            }
        }
    }

    public float[] lerpColor(float t) {
        Color c1 = color.getJavaColor();
        Color c2 = useGradient.get() ? color2.getJavaColor() : c1;
        return new float[]{
                c1.getRed()   / 255f + (c2.getRed()   / 255f - c1.getRed()   / 255f) * t,
                c1.getGreen() / 255f + (c2.getGreen() / 255f - c1.getGreen() / 255f) * t,
                c1.getBlue()  / 255f + (c2.getBlue()  / 255f - c1.getBlue()  / 255f) * t,
        };
    }

    public boolean isSupportedProjectile(ProjectileEntity projectile) {
        String name = projectile.getClass().getSimpleName();
        if (name.contains("FishingBobber") || name.contains("ExperienceBottle")) return false;
        if (name.contains("Trident"))       return drawTridents.get();
        if (projectile instanceof PersistentProjectileEntity)                     return drawArrows.get();
        if (name.contains("EnderPearl"))    return drawPearls.get();
        if (name.contains("Potion"))        return drawPotions.get();
        if (name.contains("Snowball") || name.contains("Egg"))                    return drawOthers.get();
        return false;
    }
}