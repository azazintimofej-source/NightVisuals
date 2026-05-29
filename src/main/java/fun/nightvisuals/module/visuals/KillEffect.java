package fun.nightvisuals.module.visuals;

import fun.nightvisuals.event.Event;
import fun.nightvisuals.event.impl.EventHit;
import fun.nightvisuals.event.impl.EventKillEntity;
import fun.nightvisuals.event.impl.EventRenderWorld;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.render.effects.KillEffectInstance;
import fun.nightvisuals.render.effects.killeffects.KillEffectRenderer;
import fun.nightvisuals.render.effects.killeffects.KillEffectSpawner;
import fun.nightvisuals.render.effects.killeffects.KillEffectUpdater;
import fun.nightvisuals.settings.BooleanSetting;
import fun.nightvisuals.settings.ColorSetting;
import fun.nightvisuals.settings.ModeSetting;
import fun.nightvisuals.settings.NumberSetting;
import net.minecraft.entity.LivingEntity;

import java.awt.Color;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@ModuleRegister(name = "KillEffect", description = "Эффекты при убийстве", category = Module.Category.VISUALS)
public class KillEffect extends Module {

    public static ModeSetting mode = new ModeSetting(
            "Режим",
            "Призрачный взрыв",
            "Призрачный взрыв", "Луч", "Душа", "Молния", "Осколки", "Взрыв головы", "Растворение"
    );

    public static BooleanSetting onlyPlayers = new BooleanSetting("Только игроки", false);
    public static BooleanSetting useGradient = new BooleanSetting("Градиент", true);

    public static ColorSetting singleColor = new ColorSetting("Цвет", new Color(0, 255, 100).getRGB());
    public static ColorSetting colorStart  = new ColorSetting("Цвет начала", new Color(0, 255, 100).getRGB());
    public static ColorSetting colorEnd    = new ColorSetting("Цвет конца", new Color(255, 255, 255).getRGB());

    public static NumberSetting duration      = new NumberSetting("Длительность", 1.0f, 0.1f, 1.0f, 0.1f);
    public static NumberSetting ghostCount     = new NumberSetting("Кол-во гостов", 8.0f, 3.0f, 20.0f, 1.0f);
    public static NumberSetting ghostSize      = new NumberSetting("Жирность", 0.1f, 0.05f, 1.5f, 0.01f);
    public static NumberSetting effectSize     = new NumberSetting("Размер", 1.0f, 0.3f, 3.0f, 0.1f);
    public static NumberSetting ghostRange     = new NumberSetting("Дальность гостов", 2.8f, 0.5f, 8.0f, 0.1f);
    public static NumberSetting cloudSize      = new NumberSetting("Размер тучки", 1.0f, 0.3f, 3.0f, 0.1f);

    public static ColorSetting cloudColor      = new ColorSetting("Цвет тучки", new Color(30, 30, 40).getRGB());
    public static ColorSetting overlayColor    = new ColorSetting("Цвет окрашивания моба", new Color(255, 50, 50).getRGB());

    public static NumberSetting soulHoleHeight  = new NumberSetting("Высота Чёрной дыры", 1.5f, 0.5f, 4.0f, 0.1f);
    public static BooleanSetting colorOverlay   = new BooleanSetting("Окрашивание моба", true);

    private final List<KillEffectInstance> activeEffects = new CopyOnWriteArrayList<>();

    public KillEffect() {
        singleColor.setVisible(() -> !useGradient.get());
        colorStart.setVisible(useGradient::get);
        colorEnd.setVisible(useGradient::get);

        ghostCount.setVisible(() -> mode.getMode().equalsIgnoreCase("Призрачный взрыв"));
        ghostSize.setVisible(() -> !mode.getMode().equalsIgnoreCase("Луч")
                && !mode.getMode().equalsIgnoreCase("Молния")
                && !mode.getMode().equalsIgnoreCase("Осколки"));
        ghostRange.setVisible(() -> mode.getMode().equalsIgnoreCase("Призрачный взрыв")
                || mode.getMode().equalsIgnoreCase("Взрыв головы"));

        cloudSize.setVisible(() -> mode.getMode().equalsIgnoreCase("Молния"));
        cloudColor.setVisible(() -> mode.getMode().equalsIgnoreCase("Молния"));

        overlayColor.setVisible(() -> colorOverlay.get());
        soulHoleHeight.setVisible(() -> mode.getMode().equalsIgnoreCase("Душа"));

        addSettings(
                mode, onlyPlayers, useGradient,
                singleColor, colorStart, colorEnd,
                duration, ghostCount, ghostSize, ghostRange, effectSize,
                cloudSize, cloudColor,
                overlayColor, colorOverlay,
                soulHoleHeight
        );
    }

    @Override
    public void onEvent(Event event) {
        if (!isEnabled()) return;

        if (event instanceof EventHit hitEvent) {
            if (hitEvent.getTarget() instanceof LivingEntity target) {
                KillEffectUpdater.onHit(target, onlyPlayers.get());
            }
            return;
        }

        if (event instanceof EventKillEntity killEvent) {
            KillEffectSpawner.spawn(
                    killEvent.getX(),
                    killEvent.getY(),
                    killEvent.getZ(),
                    killEvent.getEntityHeight(),
                    killEvent.getEntity(),
                    mode.getMode(),
                    useGradient.get(),
                    singleColor.getJavaColor(),
                    colorStart.getJavaColor(),
                    colorEnd.getJavaColor(),
                    duration.getFloat(),
                    Math.round(ghostCount.getFloat()),
                    ghostSize.getFloat(),
                    effectSize.getFloat(),
                    ghostRange.getFloat(),
                    overlayColor.getJavaColor(),
                    activeEffects
            );
            return;
        }

        if (event instanceof EventRenderWorld renderWorld) {
            KillEffectUpdater.tick(onlyPlayers.get());

            KillEffectRenderer.render(
                    activeEffects,
                    renderWorld.getPartialTicks(),
                    colorStart.getJavaColor(),
                    colorEnd.getJavaColor(),
                    soulHoleHeight.getFloat(),
                    cloudSize.getFloat(),
                    cloudColor.getJavaColor(),
                    overlayColor.getJavaColor()
            );
        }
    }
}
