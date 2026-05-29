package fun.nightvisuals.module.hud;

import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.settings.BooleanSetting;
import fun.nightvisuals.settings.ColorSetting;
import fun.nightvisuals.settings.ModeSetting;
import fun.nightvisuals.settings.NumberSetting;

@ModuleRegister(name = "HotBar", description = "Кастомный цвет и прозрачность хотбара", category = Module.Category.HUD)
public class HotBar extends Module {

    public static final ModeSetting hotbarMode = new ModeSetting("Режим хотбара", "Кастом", "Кастом", "Ванильный");

    public static final BooleanSetting hideVanillaStatusBars = new BooleanSetting("Скрыть ванильные статус бары", false);
    public static final BooleanSetting hideVanillaExperience = new BooleanSetting("Скрыть ванильный опыт", false);

    public static final BooleanSetting useClientColor = new BooleanSetting("Использовать цвет клиента", true);
    public static final ColorSetting color = new ColorSetting("Цвет", 0xFFFFFFFF);
    public static final NumberSetting alpha = new NumberSetting("Прозрачность", 1.0f, 0.0f, 1.0f, 0.01f);
    public static final BooleanSetting glow = new BooleanSetting("Свечение", true);
    public static final BooleanSetting barBackground = new BooleanSetting("Фон хотбара", true);
    public static final BooleanSetting slotBackground = new BooleanSetting("Фон слотов", true);
    public static final BooleanSetting selectionHighlight = new BooleanSetting("Подсветка слота", true);
    public static final BooleanSetting indicator = new BooleanSetting("Индикатор слота", true);
    public static final ModeSetting indicatorStyle = new ModeSetting("Форма индикатора", "Прямоугольная", "Прямоугольная", "Треугольная", "Квадратная");

    public static final BooleanSetting showStatusBars = new BooleanSetting("Кастомное ХП и голод", true);
    public static final BooleanSetting showExperience = new BooleanSetting("Кастомный опыт", true);
    public static final BooleanSetting showAirBar = new BooleanSetting("Кастомный воздух", true);
    public static final BooleanSetting showVanillaStatusBarsInCustom = new BooleanSetting("Ванильное ХП и голод", false);
    public static final BooleanSetting showVanillaExperienceInCustom = new BooleanSetting("Ванильный опыт", false);
    public static final BooleanSetting showVanillaMountHealthInCustom = new BooleanSetting("Ванильное хп маунта", false);

    public static final ColorSetting healthColor = new ColorSetting("Цвет ХП", 0xFFFF3333);
    public static final ColorSetting hungerColor = new ColorSetting("Цвет голода", 0xFFCC8800);

    public HotBar() {
        hideVanillaStatusBars.setVisible(() -> hotbarMode.is("Ванильный"));
        hideVanillaExperience.setVisible(() -> hotbarMode.is("Ванильный"));
        showVanillaStatusBarsInCustom.setVisible(() -> hotbarMode.is("Кастом") && !showStatusBars.get());
        showVanillaExperienceInCustom.setVisible(() -> hotbarMode.is("Кастом") && !showExperience.get());
        showVanillaMountHealthInCustom.setVisible(() -> hotbarMode.is("Кастом") && !showStatusBars.get());

        useClientColor.setVisible(() -> hotbarMode.is("Кастом"));
        color.setVisible(() -> hotbarMode.is("Кастом") && !useClientColor.get());
        alpha.setVisible(() -> hotbarMode.is("Кастом"));
        glow.setVisible(() -> hotbarMode.is("Кастом"));
        barBackground.setVisible(() -> hotbarMode.is("Кастом"));
        slotBackground.setVisible(() -> hotbarMode.is("Кастом"));
        selectionHighlight.setVisible(() -> hotbarMode.is("Кастом"));
        indicator.setVisible(() -> hotbarMode.is("Кастом"));
        indicatorStyle.setVisible(() -> hotbarMode.is("Кастом") && indicator.get());
        showStatusBars.setVisible(() -> hotbarMode.is("Кастом") && !showVanillaStatusBarsInCustom.get());
        showExperience.setVisible(() -> hotbarMode.is("Кастом") && !showVanillaExperienceInCustom.get());
        showAirBar.setVisible(() -> hotbarMode.is("Кастом") && !showVanillaStatusBarsInCustom.get());
        healthColor.setVisible(() -> hotbarMode.is("Кастом") && showStatusBars.get() && !showVanillaStatusBarsInCustom.get());
        hungerColor.setVisible(() -> hotbarMode.is("Кастом") && showStatusBars.get() && !showVanillaStatusBarsInCustom.get());

        addSettings(
                hotbarMode,
                hideVanillaStatusBars, hideVanillaExperience,
                useClientColor, color, alpha, glow, barBackground, slotBackground, selectionHighlight,
                indicator, indicatorStyle,
                showStatusBars, showExperience, showAirBar,
                showVanillaStatusBarsInCustom, showVanillaExperienceInCustom, showVanillaMountHealthInCustom,
                healthColor, hungerColor
        );
    }
}