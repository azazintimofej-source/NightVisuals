package fun.nightvisuals.module.visuals;

import fun.nightvisuals.event.Event;
import fun.nightvisuals.event.impl.EventRender3D;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.render.effects.blockoverlay.BlockOverlayRenderer;
import fun.nightvisuals.render.effects.blockoverlay.BlockOverlayUtils;
import fun.nightvisuals.settings.BooleanSetting;
import fun.nightvisuals.settings.ColorSetting;
import fun.nightvisuals.settings.ModeSetting;
import fun.nightvisuals.settings.NumberSetting;

import java.awt.Color;

@ModuleRegister(
        name = "BlockOverlay",
        description = "Кастомная обводка блока при прицеливании",
        category = Module.Category.VISUALS
)
public class BlockOverlay extends Module {

    public static ModeSetting style = new ModeSetting(
            "Стиль", "Plasma",
            "Плазма", "Плазма 2", "Пульс", "Неон", "Галактика", "Волны", "Звёзды"
    );

    public static BooleanSetting gradient    = new BooleanSetting("Градиент", true);
    public static ColorSetting  color1       = new ColorSetting("Цвет 1",     new Color(0, 200, 255).getRGB());
    public static ColorSetting  color2       = new ColorSetting("Цвет 2",     new Color(255, 0, 180).getRGB());
    public static ColorSetting  solidColor   = new ColorSetting("Цвет",       new Color(0, 200, 255).getRGB());

    public static NumberSetting fillStr      = new NumberSetting("Заливка",        0.35f, 0.0f, 1.0f, 0.01f);
    public static NumberSetting outlineStr   = new NumberSetting("Обводка",     0.7f,  0.0f, 1.0f, 0.01f);
    public static NumberSetting lineW        = new NumberSetting("Толщина",       1.5f,  0.5f, 5.0f, 0.1f);
    public static NumberSetting expandVal    = new NumberSetting("Расширение",      0.002f,0.0f, 0.05f,0.001f);
    public static NumberSetting speedVal     = new NumberSetting("Скорость",       1.0f,  0.1f, 3.0f, 0.1f);
    public static NumberSetting intensityVal = new NumberSetting("Интенсивность",   1.0f,  0.1f, 2.0f, 0.1f);
    public static NumberSetting wavesScale   = new NumberSetting("Размер волн",  0.5f,  0.1f, 2.0f, 0.05f);
    public static NumberSetting plasmaScale  = new NumberSetting("Размер плазмы", 0.5f,  0.1f, 2.0f, 0.05f);
    public static NumberSetting fillScale    = new NumberSetting("Размер заливки", 0.5f,  0.1f, 2.0f, 0.05f);
    public static BooleanSetting bloom       = new BooleanSetting("Блум",      true);
    public static NumberSetting bloomStr     = new NumberSetting("Сила бума", 2.0f,  0.0f, 5.0f, 0.1f);
    public static NumberSetting bloomPass    = new NumberSetting("Блум пассы", 3,     1,    10,    1);
    public static BooleanSetting smooth      = new BooleanSetting("Плавность",     true);
    public static BooleanSetting animation   = new BooleanSetting("Анимация",    true);
    public static BooleanSetting outlineBlink = new BooleanSetting("Моргание обводки", true);

    private final BlockOverlayRenderer renderer = new BlockOverlayRenderer();

    public BlockOverlay() {
        color1.setVisible(gradient::get);
        color2.setVisible(gradient::get);
        solidColor.setVisible(() -> !gradient.get());

        wavesScale.setVisible(() -> BlockOverlayUtils.getNormalizedMode().equalsIgnoreCase("Waves"));
        plasmaScale.setVisible(() -> {
            String m = BlockOverlayUtils.getNormalizedMode();
            return m.equalsIgnoreCase("Plasma") || m.equalsIgnoreCase("Plasma 2");
        });
        fillScale.setVisible(() -> {
            String m = BlockOverlayUtils.getNormalizedMode();
            return !m.equalsIgnoreCase("Waves") && !m.equalsIgnoreCase("Plasma") && !m.equalsIgnoreCase("Plasma 2");
        });
        addSettings(
                style, gradient, color1, color2, solidColor,
                fillStr, outlineStr, lineW, expandVal,
                speedVal, intensityVal, wavesScale, plasmaScale, fillScale,
                smooth, animation, outlineBlink, bloom, bloomStr, bloomPass
        );
    }

    @Override
    public void onEvent(Event event) {
        if (!ConfigFetcher.getBool("blockOverlay")) return;
        if (event instanceof EventRender3D e) {
            renderer.render(e.getMatrixStack(), e.getCameraPos(), e.getPartialTicks(), e.isFirstPerson());
        }
    }

    @Override
    public void onDisable() {
        super.onDisable();
        renderer.release();
    }
}
