package fun.nightvisuals.module.visuals;

import fun.nightvisuals.event.Event;
import fun.nightvisuals.event.impl.EventRenderWorld;
import fun.nightvisuals.event.impl.EventTick;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.render.effects.customworld.*;
import fun.nightvisuals.render.effects.hitparticles.*;
import fun.nightvisuals.settings.BooleanSetting;
import fun.nightvisuals.settings.ColorSetting;
import fun.nightvisuals.settings.ModeSetting;
import fun.nightvisuals.settings.NumberSetting;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

@ModuleRegister(name = "CustomWorld", description = "Визуальное оформление мира", category = Module.Category.VISUALS)
public class CustomWorld extends Module implements IHitParticleConfig {

    private final List<GhostPoint> ghostPoints = new ArrayList<>();
    private final WorldGhostUpdater ghostUpdater = new WorldGhostUpdater();

    // particles from HitParticles system
    private final List<HitParticleState> hitParticles = new ArrayList<>();
    private final Random spawnRandom = new Random();

    // ── Fog ──────────────────────────────────────────────────────────────────
    public final BooleanSetting customFog      = new BooleanSetting("Кастомный туман", true);
    public final BooleanSetting customSky      = new BooleanSetting("Кастомное небо", true);
    public final ColorSetting   skyColor       = new ColorSetting("Цвет неба",    new Color(120, 100, 255).getRGB());
    public final ColorSetting   fogColor       = new ColorSetting("Цвет тумана",  new Color(214, 196, 255).getRGB());
    public final ColorSetting   blindnessColor = new ColorSetting("Цвет слепоты", new Color(54, 48, 78).getRGB());
    public final NumberSetting  fogDistance    = new NumberSetting("Дальность тумана",  0.55f, 0.0f, 5.0f, 0.01f);
    public final NumberSetting  fogSoftness    = new NumberSetting("Мягкость тумана",   0.72f, 0.0f, 5.0f, 0.01f);
    public final NumberSetting  fogStrength    = new NumberSetting("Сила тумана",       0.88f, 0.0f, 5.0f, 0.01f);
    public final BooleanSetting showStars      = new BooleanSetting("Звёзды", true);

    // ── Particles (exact copy of HitParticles settings) ──────────────────────
    public final BooleanSetting particles  = new BooleanSetting("Частицы", true);
    public final ModeSetting    shape      = new ModeSetting("Фигура", "Круг",
            "Призраки", "Круг", "Квадрат", "Сердце", "Звезда", "Доллар", "Молния",
            "Куб", "Ромб", "Снежинка", "Спираль", "Крест");
    public final ModeSetting    moveMode   = new ModeSetting("Движение", "Физика", "Обычный", "Физика");
    public final BooleanSetting useGradient  = new BooleanSetting("Градиент", true);
    public final ColorSetting   singleColor  = new ColorSetting("Цвет",        new Color(0, 180, 255).getRGB());
    public final ColorSetting   colorStart   = new ColorSetting("Цвет начала", new Color(255, 255, 255).getRGB());
    public final ColorSetting   colorEnd     = new ColorSetting("Цвет конца",  new Color(0, 180, 255).getRGB());
    public final NumberSetting  amount       = new NumberSetting("Количество",        1,     1,    50,    1);
    public final NumberSetting  radius       = new NumberSetting("Радиус спавна",    20,     5,    50,    1);
    public final NumberSetting  size         = new NumberSetting("Размер",        0.15f, 0.05f,  0.8f, 0.01f);
    public final NumberSetting  speed        = new NumberSetting("Скорость",       1.0f,  0.1f,  5.0f,  0.1f);
    public final NumberSetting  fallSpeed    = new NumberSetting("Скорость падения", 1.0f, 0.0f,  5.0f,  0.1f);
    public final NumberSetting  lifeTime     = new NumberSetting("Время жизни",    5000,   500, 15000,  100);
    public final NumberSetting  gravity      = new NumberSetting("Гравитация",   0.015f, 0.001f, 0.05f, 0.001f);
    public final NumberSetting  spread       = new NumberSetting("Разброс",        1.0f,  0.1f,  3.0f,  0.1f);

    // ── Ghost settings ────────────────────────────────────────────────────────
    public final NumberSetting ghostRadius      = new NumberSetting("Радиус призрака",         1.0f, 0.1f,  3.0f, 0.1f);
    public final NumberSetting ghostLength      = new NumberSetting("Длина хвоста",            1.8f, 0.1f,  5.0f, 0.1f);
    public final NumberSetting ghostSize        = new NumberSetting("Размер призрака",          0.1f, 0.05f, 1.5f, 0.01f);
    public final NumberSetting ghostCount       = new NumberSetting("Кол-во призраков",         4.0f, 1.0f, 10.0f, 1.0f);
    public final NumberSetting ghostSpawnRadius = new NumberSetting("Радиус спавна призраков",    15,    5,    40,    1);
    public final NumberSetting ghostSpeed       = new NumberSetting("Скорость призраков",        1.0f, 0.1f,  3.0f, 0.1f);

    public CustomWorld() {
        blindnessColor.setVisible(customFog::get);
        fogColor.setVisible(customFog::get);
        fogDistance.setVisible(customFog::get);
        fogSoftness.setVisible(customFog::get);
        fogStrength.setVisible(customFog::get);

        skyColor.setVisible(customSky::get);
        showStars.setVisible(customSky::get);

        // particle settings visibility
        shape.setVisible(particles::get);
        moveMode.setVisible(() -> particles.get() && !isGhost());
        useGradient.setVisible(() -> particles.get() && !isGhost());
        singleColor.setVisible(() -> particles.get() && !isGhost() && !useGradient.get());
        colorStart.setVisible(() -> particles.get() && !isGhost() && useGradient.get());
        colorEnd.setVisible(() -> particles.get() && !isGhost() && useGradient.get());
        amount.setVisible(() -> particles.get() && !isGhost());
        radius.setVisible(() -> particles.get() && !isGhost());
        size.setVisible(() -> particles.get() && !isGhost());
        speed.setVisible(() -> particles.get() && !isGhost());
        fallSpeed.setVisible(() -> particles.get() && !isGhost());
        lifeTime.setVisible(() -> particles.get() && !isGhost());
        gravity.setVisible(() -> particles.get() && !isGhost());
        spread.setVisible(() -> particles.get() && !isGhost());

        ghostRadius.setVisible(() -> particles.get() && isGhost());
        ghostLength.setVisible(() -> particles.get() && isGhost());
        ghostSize.setVisible(() -> particles.get() && isGhost());
        ghostCount.setVisible(() -> particles.get() && isGhost());
        ghostSpawnRadius.setVisible(() -> particles.get() && isGhost());
        ghostSpeed.setVisible(() -> particles.get() && isGhost());

        addSettings(
                customFog, blindnessColor, fogColor, fogDistance, fogSoftness, fogStrength,
                customSky, skyColor, showStars,
                particles, shape, moveMode, useGradient, singleColor, colorStart, colorEnd,
                amount, radius, spread, size, speed, fallSpeed, lifeTime, gravity,
                ghostRadius, ghostLength, ghostSize, ghostCount, ghostSpawnRadius, ghostSpeed
        );
    }

    private boolean isGhost() {
        return shape.getMode().equals("Призраки");
    }

    @Override
    public void onEvent(Event event) {
        if (!ConfigFetcher.getBool("customWorld")) return;
        if (event instanceof EventTick) {
            onTickParticles();
        } else if (event instanceof EventRenderWorld e) {
            render(e.getMatrixStack(), e.getPartialTicks());
        }
    }

    @Override
    public void onTick() {
        // handled via EventTick in onEvent
    }

    private void onTickParticles() {
        if (mc.player == null || mc.world == null || !particles.getValue()) {
            hitParticles.clear();
            ghostPoints.clear();
            return;
        }

        if (isGhost()) {
            hitParticles.clear();
            ghostUpdater.update(ghostPoints, Math.round(ghostCount.getFloat()),
                    ghostSpawnRadius.getFloat(), ghostSpeed.getFloat());
            return;
        }

        ghostPoints.clear();

        // tick existing particles
        HitParticleUpdater.tick(this, hitParticles);

        // ambient spawn: periodically spawn particles around the player
        if (spawnRandom.nextInt(3) == 0 && hitParticles.size() < 220) {
            int toSpawn = Math.min((int) amount.getFloat(), 220 - hitParticles.size());
            float r = radius.getFloat();
            float sp = spread.getFloat();
            ThreadLocalRandom rng = ThreadLocalRandom.current();
            for (int i = 0; i < toSpawn; i++) {
                double angle = rng.nextDouble() * Math.PI * 2;
                double dist  = r * (0.3 + rng.nextDouble() * 0.7) * sp;
                double px = mc.player.getX() + Math.cos(angle) * dist;
                double py = mc.player.getY() + 1.0 + rng.nextDouble() * 2.0;
                double pz = mc.player.getZ() + Math.sin(angle) * dist;
                HitParticleSpawner.spawnAt(this, hitParticles, px, py, pz, 0.5);
            }
        }
    }

    private void render(MatrixStack matrices, float tickDelta) {
        if (!particles.getValue()) return;

        if (isGhost()) {
            Color c1 = useGradient.get() ? colorStart.getJavaColor() : singleColor.getJavaColor();
            Color c2 = useGradient.get() ? colorEnd.getJavaColor() : c1;
            Vec3d camPos = mc.gameRenderer.getCamera().getPos();
            WorldGhostRenderer.render(ghostPoints, camPos, c1, c2,
                    ghostSize.getFloat(), ghostSpawnRadius.getFloat() + 30);
            return;
        }

        if (hitParticles.isEmpty()) return;
        HitParticleRenderer.render(this, hitParticles, matrices, tickDelta);
    }

    // ── IHitParticleConfig ────────────────────────────────────────────────────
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
