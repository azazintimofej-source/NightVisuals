package fun.nightvisuals.module.visuals;

import fun.nightvisuals.event.Event;
import fun.nightvisuals.event.impl.EventHit;
import fun.nightvisuals.event.impl.EventRenderWorld;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.render.effects.targetesp.TargetESPRenderer;
import fun.nightvisuals.settings.*;
import net.minecraft.entity.LivingEntity;

import java.awt.Color;

@ModuleRegister(
        name = "TargetESP",
        description = "Визуал текущей цели",
        category = Module.Category.VISUALS
)
public class TargetESP extends Module {

            public final ModeSetting    mode            = new ModeSetting("Режим", "Призраки",
                "Призраки", "Трейлы", "Круг", "Маркер");
    public final BooleanSetting onlyPlayers     = new BooleanSetting("Только игроки", false);
    public final BooleanSetting useGradient     = new BooleanSetting("Градиент", true);
    public final ColorSetting   singleColor     = new ColorSetting("Цвет",          new Color(0, 255, 100).getRGB());
    public final ColorSetting   colorStart      = new ColorSetting("Цвет начала",   new Color(0, 255, 100).getRGB());
    public final ColorSetting   colorEnd        = new ColorSetting("Цвет конца",    new Color(255, 255, 255).getRGB());
    public final NumberSetting  speed           = new NumberSetting("Скорость",     2.3f, 0.1f, 10f, 0.1f);
    public final NumberSetting  radius          = new NumberSetting("Радиус",       1.0f, 0.1f, 3.0f, 0.1f);
    public final NumberSetting  length          = new NumberSetting("Длина",        1.8f, 0.1f, 5.0f, 0.1f);
    public final NumberSetting  ghostSize       = new NumberSetting("Жирность",     0.1f, 0.05f, 1.5f, 0.01f);
    public final NumberSetting  markerSize      = new NumberSetting("Размер маркера", 0.4f, 0.05f, 2.0f, 0.01f);
    public final NumberSetting  count           = new NumberSetting("Кол-во",       4f, 1f, 20f, 1f);
    public final NumberSetting  maxDist         = new NumberSetting("Дистанция",    3f, 1f, 4f, 1f);
        public final ModeSetting    orbitPath       = new ModeSetting("Траектория", "Летающая",
            "Летающая", "Змейка", "Пульс", "Орбита");
    public final ModeSetting    orbitMaterial   = new ModeSetting("Материал", "Голографический",
            "Голографический", "Неоновый", "Кристалл", "Призма", "Галактика");
    public final NumberSetting  orbitHeight     = new NumberSetting("Высота орбиты",  0.72f, 0.2f, 1.2f, 0.01f);
    public final NumberSetting  orbitSize       = new NumberSetting("Размер ромба",   0.20f, 0.03f, 0.9f, 0.01f);
    public final NumberSetting  orbitGlow       = new NumberSetting("Сила свечения",  1.8f, 0.1f, 5f, 0.1f);
    public final BooleanSetting snakeCritTwist  = new BooleanSetting("Закрутка при крите", true);
    public final BooleanSetting compactDiamonds = new BooleanSetting("Компактные ромбы", false);

    private static final long   COMBO_WINDOW_MS    = 3000L;
    private static final int    MAX_COMBO_LEVEL    = 5;

    private int   lastCritTargetId = -1;
    private long  lastCritTime     = 0L;
    private int   comboLevel       = 0;
    float         displayedTwist   = 0f;
    public LivingEntity currentTarget;

    public TargetESP() {
        singleColor.setVisible(() -> !useGradient.get());
        colorStart.setVisible(useGradient::get);
        colorEnd.setVisible(useGradient::get);
        ghostSize.setVisible(() -> !mode.getMode().equalsIgnoreCase("Маркер"));
        length.setVisible(() -> true);
        orbitPath.setVisible(() -> false);
        orbitMaterial.setVisible(() -> false);
        orbitHeight.setVisible(() -> false);
        orbitSize.setVisible(() -> false);
        orbitGlow.setVisible(() -> false);
        snakeCritTwist.setVisible(() -> false);
        compactDiamonds.setVisible(() -> false);
        markerSize.setVisible(() -> mode.getMode().equalsIgnoreCase("Маркер"));

        addSettings(mode, onlyPlayers, useGradient, singleColor, colorStart, colorEnd,
            speed, radius, length, ghostSize, markerSize, count, maxDist);
    }

    @Override
    public void onEvent(Event event) {
        if (!ConfigFetcher.getBool("targetESP")) return;

        if (event instanceof EventHit e) {
            if (e.isCrit() && e.getTarget() instanceof LivingEntity living) {
                long now = System.currentTimeMillis();
                int  id  = living.getId();
                comboLevel = (id == lastCritTargetId && (now - lastCritTime) <= COMBO_WINDOW_MS && comboLevel > 0)
                        ? Math.min(MAX_COMBO_LEVEL, comboLevel + 1) : 1;
                lastCritTargetId = id;
                lastCritTime     = now;
            }
            return;
        }
        if (event instanceof EventRenderWorld e) {
            float safePartialTicks = Math.min(e.getPartialTicks(), 1.0f);
            TargetESPRenderer.render(this, e.getMatrixStack(), safePartialTicks);
        }
    }

    @Override
    public void onDisable() {
        comboLevel = 0;
        displayedTwist = 0f;
        lastCritTargetId = -1;
        currentTarget = null;
    }

    public void tickTwistDecay(float partialTicks) {
        float dt = Math.min(partialTicks, 1.0f);

        if (comboLevel <= 0) {
            displayedTwist += (0f - displayedTwist) * Math.min(1f, 1.5f * dt);
            if (displayedTwist < 0.003f) displayedTwist = 0f;
        }
    }
}