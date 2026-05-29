package fun.nightvisuals.module.visuals;

import fun.nightvisuals.event.Event;
import fun.nightvisuals.event.impl.EventRender3D;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.render.color.EffectColorSampler;
import fun.nightvisuals.render.effects.move.MoveEffectRenderer;
import fun.nightvisuals.render.effects.move.MoveParticleSpawner;
import fun.nightvisuals.render.effects.move.MoveParticleState;
import fun.nightvisuals.render.effects.move.MoveWaveState;
import fun.nightvisuals.settings.BooleanSetting;
import fun.nightvisuals.settings.ColorSetting;
import fun.nightvisuals.settings.ModeSetting;
import fun.nightvisuals.settings.NumberSetting;
import net.minecraft.util.math.MathHelper;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

@ModuleRegister(
        name = "MoveEffects",
        description = "Эффекты при ходьбе",
        category = Module.Category.VISUALS
)
public class MoveEffects extends Module {

    public final ModeSetting style = new ModeSetting("Стиль", "Волна",
            "3D Треугольники", "Неон Ромб", "Призраки", "Волна");
    public final BooleanSetting gradient  = new BooleanSetting("Градиент", true);
    public final ColorSetting color1    = new ColorSetting("Цвет 1", new Color(150, 0, 255).getRGB());
    public final ColorSetting color2    = new ColorSetting("Цвет 2", new Color(0, 255, 200).getRGB());
    public final ColorSetting solidColor = new ColorSetting("Цвет", new Color(150, 0, 255).getRGB());
    public final BooleanSetting firstPerson = new BooleanSetting("Видно от 1-го лица", true);
    public final NumberSetting amount    = new NumberSetting("Количество",   6.0f, 1.0f,  20.0f, 1.0f);
    public final NumberSetting lifeTime  = new NumberSetting("Время жизни", 800f, 200f, 3000f, 100f);
    public final NumberSetting size = new NumberSetting("Размер",      0.6f, 0.1f,   2.0f, 0.05f);

    private final List<MoveParticleState> particles = new ArrayList<>();
    private final List<MoveWaveState> waves = new ArrayList<>();

    private double  walkedDistance = 0;
    private boolean wasOnGround = true;
    private double  airMoveDistance = 0;

    private static final double MIN_LANDING_MOVE = 0.5;

    public MoveEffects() {
        addSettings(style, gradient, color1, color2, solidColor, firstPerson, amount, lifeTime, size);
        color1.setVisible(gradient::get);
        color2.setVisible(gradient::get);
        solidColor.setVisible(() -> !gradient.get());
    }

    @Override
    public void onEvent(Event event) {
        if (!ConfigFetcher.getBool("moveEffects")) return;
        if (event instanceof EventRender3D e) {
            MoveEffectRenderer.render(this, particles, waves, e.getMatrixStack(), e.getPartialTicks());
        }
    }

    @Override
    public void onTick() {
        if (!ConfigFetcher.getBool("moveEffects") || mc.player == null || mc.world == null || !this.isEnabled()) {
            particles.clear();
            waves.clear();
            walkedDistance  = 0;
            airMoveDistance = 0;
            wasOnGround    = true;
            return;
        }

        long  now  = System.currentTimeMillis();
        float life = lifeTime.getFloat();
        particles.removeIf(p -> (now - p.startTime) > life);
        waves.removeIf(w -> (now - w.startTime) > life);

        boolean onGround   = mc.player.isOnGround();
        boolean isWaveMode = isWaveMode();

        double playerX = mc.player.getX();
        double playerY = mc.player.getY();
        double playerZ = mc.player.getZ();

        double dx = playerX - mc.player.prevX;
        double dz = playerZ - mc.player.prevZ;
        double horizontalMove = Math.sqrt(dx * dx + dz * dz);

        if (!onGround) {
            airMoveDistance += horizontalMove;
        }

        if (onGround && !wasOnGround) {
            if (airMoveDistance >= MIN_LANDING_MOVE) {
                if (isWaveMode) {
                    waves.add(new MoveWaveState(playerX, playerY + 0.02, playerZ, 0f, true));
                } else {
                    MoveParticleSpawner.spawnParticles(this, particles, playerX, playerY, playerZ);
                }
            }
            airMoveDistance = 0;
        }
        wasOnGround = onGround;

        if (horizontalMove > 0.02) {
            walkedDistance += horizontalMove;
            if (walkedDistance >= 0.7 && onGround) {
                float smoothYaw = MathHelper.lerp(0.5f, mc.player.prevYaw, mc.player.getYaw());
                if (isWaveMode) {
                    waves.add(new MoveWaveState(playerX, playerY + 0.05, playerZ, smoothYaw, false));
                } else {
                    MoveParticleSpawner.spawnParticles(this, particles, playerX, playerY, playerZ);
                }
                walkedDistance = 0;
            }
        } else if (onGround) {
            walkedDistance = 0;
        }

        for (MoveParticleState p : particles) p.tick();
    }

    public boolean isWaveMode() {
        return style.getMode().equalsIgnoreCase("Волна");
    }

    public int sampleColor(float progress) {
        if (gradient.get()) {
            return EffectColorSampler.sample(
                    color1.getColor() | 0xFF000000,
                    color2.getColor() | 0xFF000000,
                    progress);
        }
        return solidColor.getColor() | 0xFF000000;
    }
}