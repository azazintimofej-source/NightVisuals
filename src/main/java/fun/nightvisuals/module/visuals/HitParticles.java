package fun.nightvisuals.module.visuals;

import fun.nightvisuals.event.Event;
import fun.nightvisuals.event.impl.EventHit;
import fun.nightvisuals.event.impl.EventRenderWorld;
import fun.nightvisuals.event.impl.EventTick;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.render.effects.hitparticles.*;
import fun.nightvisuals.settings.BooleanSetting;
import fun.nightvisuals.settings.ColorSetting;
import fun.nightvisuals.settings.ModeSetting;
import fun.nightvisuals.settings.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

@ModuleRegister(
        name = "HitParticles",
        description = "Эффекты ударов",
        category = Module.Category.VISUALS
)
public class HitParticles extends Module implements IHitParticleConfig {

        public final ModeSetting shape = new ModeSetting("Фигура", "Круг",
            "Круг", "Квадрат", "Сердце", "Звезда", "Доллар", "Молния",
            "Куб", "Ромб", "Снежинка", "Спираль", "Крест");
    public final ModeSetting moveMode = new ModeSetting("Движение", "Физика", "Обычный", "Физика");
    public final BooleanSetting onlyCrit = new BooleanSetting("Только криты", false);
    public final BooleanSetting useGradient = new BooleanSetting("Градиент", true);
    public final ColorSetting singleColor = new ColorSetting("Цвет",          new Color(0, 180, 255).getRGB());
    public final ColorSetting colorStart = new ColorSetting("Цвет начала",   new Color(255, 255, 255).getRGB());
    public final ColorSetting colorEnd = new ColorSetting("Цвет конца",    new Color(0, 180, 255).getRGB());
    public final NumberSetting amount = new NumberSetting("Количество",   15,    1,    50,   1);
    public final NumberSetting size = new NumberSetting("Размер",       0.15f, 0.05f, 0.8f, 0.01f);
    public final NumberSetting speed = new NumberSetting("Скорость",        1.0f,  0.1f,  5.0f, 0.1f);
    public final NumberSetting fallSpeed = new NumberSetting("Скорость падения", 1.0f,  0.0f,  5.0f, 0.1f);
    public final NumberSetting lifeTime = new NumberSetting("Время жизни",  1500,  500,  5000, 100);
    public final NumberSetting gravity = new NumberSetting("Гравитация",   0.015f, 0.001f, 0.05f, 0.001f);
    public final NumberSetting spread = new NumberSetting("Разброс",      1.0f,  0.1f,  3.0f,  0.1f);

    private final List<HitParticleState> particles = new ArrayList<>();

    public HitParticles() {
        singleColor.setVisible(() -> !useGradient.get());
        colorStart.setVisible(useGradient::get);
        colorEnd.setVisible(useGradient::get);
        addSettings(shape, moveMode, onlyCrit,
                useGradient, singleColor, colorStart, colorEnd,
                amount, spread, size, speed, fallSpeed, lifeTime, gravity);
    }

    @Override
    public void onEvent(Event event) {
        if (!ConfigFetcher.getBool("hitParticles")) return;
        if (event instanceof EventHit e) {
            if (onlyCrit.get()) {
                MinecraftClient mc = MinecraftClient.getInstance();
                if (mc.player == null) return;
                PlayerEntity player = mc.player;

                float h = player.getAttackCooldownProgress(0.5F);
                boolean isFalling = player.fallDistance > 0.0F || player.getVelocity().y < 0.0;
                boolean isCrit = h > 0.9F
                        && isFalling
                        && !player.isOnGround()
                        && !player.isClimbing()
                        && !player.isTouchingWater()
                        && !player.hasStatusEffect(StatusEffects.BLINDNESS)
                        && !player.hasVehicle()
                        && !player.isSprinting();

                if (!isCrit) return;
            }
            if (e.getTarget() != null) HitParticleSpawner.spawnForEntity(this, particles, e.getTarget());
            else                       HitParticleSpawner.spawnAt(this, particles, e.getX(), e.getY(), e.getZ(), e.getHeight());
        } else if (event instanceof EventTick) {
            HitParticleUpdater.tick(this, particles);
        } else if (event instanceof EventRenderWorld e) {
            HitParticleRenderer.render(this, particles, e.getMatrixStack(), e.getPartialTicks());
        }
    }

    // IHitParticleConfig
    @Override public int     getLifeTime()    { return lifeTime.getInt(); }
    @Override public float   getGravity()     { return gravity.getFloat(); }
    @Override public float   getSize()        { return size.getFloat(); }
    @Override public float   getSpeed()       { return speed.getFloat(); }
    @Override public float   getFallSpeed()   { return fallSpeed.getFloat(); }
    @Override public float   getSpread()      { return spread.getFloat(); }
    @Override public int     getAmount()      { return (int) amount.getFloat(); }
    @Override public String  getMoveMode()    { return moveMode.getMode(); }
    @Override public boolean isGradient()     { return useGradient.get(); }
    @Override public Color   getColorStart()  { return colorStart.getJavaColor(); }
    @Override public Color   getColorEnd()    { return colorEnd.getJavaColor(); }
    @Override public Color   getSingleColor() { return singleColor.getJavaColor(); }
    @Override public String  getShape()       { return shape.getMode(); }
}