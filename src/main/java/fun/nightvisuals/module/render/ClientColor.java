package fun.nightvisuals.module.render;

import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.settings.BooleanSetting;
import fun.nightvisuals.settings.ColorSetting;
import fun.nightvisuals.settings.ModeSetting;

import java.awt.Color;

@ModuleRegister(name = "ClientColor", description = "Настройка темы клиента", category = Module.Category.RENDER)
public class ClientColor extends Module {

    private static final int DARK_BG         = 0xFF06000e;
    private static final int DARK_PANEL      = 0xFF06000e;
    private static final int DARK_CARD       = 0xFF0D0818;
    private static final int DARK_CARD_HOVER = 0xFF1A1030;
    private static final int DARK_TEXT       = 0xFFFFFFFF;
    private static final int DARK_SUBTEXT    = 0xFF9080B0;
    private static final int DEFAULT_ACCENT_START = 0xFFa855f7;
    private static final int DEFAULT_ACCENT_END   = 0xFFc084fc;

    private static final int MIDNIGHT_BG         = 0xFF080818;
    private static final int MIDNIGHT_PANEL      = 0xFF080818;
    private static final int MIDNIGHT_CARD       = 0xFF0E0E28;
    private static final int MIDNIGHT_CARD_HOVER = 0xFF1C1C40;
    private static final int MIDNIGHT_BORDER     = 0xFF1E1E44;
    private static final int MIDNIGHT_TEXT       = 0xFFE8E4F8;
    private static final int MIDNIGHT_SUBTEXT    = 0xFF7878B0;
    private static final int MIDNIGHT_ACCENT     = 0xFF6366f1;
    private static final int MIDNIGHT_ACCENT2    = 0xFFa5b4fc;

    private static final int GRAY_BG         = 0xFF1A1A1E;
    private static final int GRAY_PANEL      = 0xFF1A1A1E;
    private static final int GRAY_CARD       = 0xFF222228;
    private static final int GRAY_CARD_HOVER = 0xFF2E2E36;
    private static final int GRAY_BORDER     = 0xFF2A2A34;
    private static final int GRAY_SUBTEXT    = 0xFF8888A0;

    private static final int LIGHT_BG         = 0xFFFAF8FF;
    private static final int LIGHT_PANEL      = 0xFFFFFFFF;
    private static final int LIGHT_CARD       = 0xFFF5F0FC;
    private static final int LIGHT_CARD_HOVER = 0xFFE8E0F4;
    private static final int LIGHT_BORDER     = 0xFFD8CCE8;
    private static final int LIGHT_TEXT       = 0xFF1C0A33;
    private static final int LIGHT_SUBTEXT    = 0xFF6B5590;
    private static final int LIGHT_ACCENT     = 0xFF7c3aed;
    private static final int LIGHT_ACCENT2    = 0xFF9333ea;

    public static final ModeSetting theme = new ModeSetting("Тема", "Тёмная", "Тёмная", "Светлая", "Серая", "Midnight", "Кастом");
    public static final BooleanSetting gradient = new BooleanSetting("Градиент", false);
    public static final ColorSetting customColor = new ColorSetting("Цвет", new Color(168, 85, 247).getRGB());
    public static final ColorSetting gradientColor1 = new ColorSetting("Цвет 1", new Color(168, 85, 247).getRGB());
    public static final ColorSetting gradientColor2 = new ColorSetting("Цвет 2", new Color(192, 132, 252).getRGB());

    public ClientColor() {
        gradient.setVisible(() -> theme.is("Кастом"));
        customColor.setVisible(() -> theme.is("Кастом") && !gradient.get());
        gradientColor1.setVisible(() -> theme.is("Кастом") && gradient.get());
        gradientColor2.setVisible(() -> theme.is("Кастом") && gradient.get());
        addSettings(theme, gradient, customColor, gradientColor1, gradientColor2);
        setEnabled(true);
    }

    public static boolean isNeon() {
        return true;
    }

    public static boolean isModern() {
        return false;
    }

    public static boolean isWhiteTheme() {
        return theme.is("Светлая");
    }

    public static boolean isGradientEnabled() {
        return theme.is("Кастом") && gradient.get();
    }

    public static int getAccentColor() {
        if (isGradientEnabled()) return opaque(gradientColor1.getColor());
        if (theme.is("Кастом")) return opaque(customColor.getColor());
        if (theme.is("Midnight")) return MIDNIGHT_ACCENT;
        if (theme.is("Светлая")) return LIGHT_ACCENT;
        return DEFAULT_ACCENT_START;
    }

    public static int getAccentSecondaryColor() {
        if (isGradientEnabled()) return opaque(gradientColor2.getColor());
        if (theme.is("Кастом")) return mix(getAccentColor(), 0xFFFFFFFF, 0.16f);
        if (theme.is("Midnight")) return MIDNIGHT_ACCENT2;
        if (theme.is("Светлая")) return LIGHT_ACCENT2;
        return DEFAULT_ACCENT_END;
    }

    public static int getBGColor() {
        if (theme.is("Светлая")) return LIGHT_BG;
        if (theme.is("Серая")) return GRAY_BG;
        if (theme.is("Midnight")) return MIDNIGHT_BG;
        if (theme.is("Кастом")) return mix(DARK_BG, getAccentColor(), 0.04f);
        return DARK_BG;
    }

    public static int getPanelColor() {
        if (theme.is("Светлая")) return LIGHT_PANEL;
        if (theme.is("Серая")) return GRAY_PANEL;
        if (theme.is("Midnight")) return MIDNIGHT_PANEL;
        if (theme.is("Кастом")) return mix(DARK_PANEL, getAccentColor(), 0.06f);
        return DARK_PANEL;
    }

    public static int getCardColor() {
        if (theme.is("Светлая")) return LIGHT_CARD;
        if (theme.is("Серая")) return GRAY_CARD;
        if (theme.is("Midnight")) return MIDNIGHT_CARD;
        if (theme.is("Кастом")) return mix(DARK_CARD, getAccentColor(), 0.10f);
        return DARK_CARD;
    }

    public static int getCardHoverColor() {
        if (theme.is("Светлая")) return LIGHT_CARD_HOVER;
        if (theme.is("Серая")) return GRAY_CARD_HOVER;
        if (theme.is("Midnight")) return MIDNIGHT_CARD_HOVER;
        if (theme.is("Кастом")) return mix(DARK_CARD_HOVER, getAccentColor(), 0.16f);
        return DARK_CARD_HOVER;
    }

    public static int getTextColor() {
        if (theme.is("Светлая")) return LIGHT_TEXT;
        if (theme.is("Midnight")) return MIDNIGHT_TEXT;
        return DARK_TEXT;
    }

    public static int getSubTextColor() {
        if (theme.is("Светлая")) return LIGHT_SUBTEXT;
        if (theme.is("Серая")) return GRAY_SUBTEXT;
        if (theme.is("Midnight")) return MIDNIGHT_SUBTEXT;
        if (theme.is("Кастом")) return mix(DARK_SUBTEXT, getAccentColor(), 0.12f);
        return DARK_SUBTEXT;
    }

    public static int getBorderColor() {
        if (theme.is("Светлая")) return LIGHT_BORDER;
        if (theme.is("Серая")) return GRAY_BORDER;
        if (theme.is("Midnight")) return MIDNIGHT_BORDER;
        if (theme.is("Кастом")) return mix(0xFF1A1030, getAccentColor(), 0.14f);
        return 0xFF1A1030;
    }

    public static int getSeparatorColor() {
        if (theme.is("Светлая")) return 0x30403050;
        if (theme.is("Серая")) return 0x35808090;
        if (theme.is("Midnight")) return withAlpha(0xFF14142E, 0x60);
        if (theme.is("Кастом")) return withAlpha(mix(0xFF12081E, getAccentColor(), 0.18f), 0x50);
        return withAlpha(0xFF12081E, 0x60);  // Divider from Dark.xaml
    }

    public static int getHeaderDimColor() {
        if (theme.is("Светлая")) return 0xFFD8D1E2;
        if (theme.is("Серая")) return 0xFF28282E;
        if (theme.is("Midnight")) return 0xFF14142E;
        if (theme.is("Кастом")) return mix(0xFF12081E, getAccentColor(), 0.10f);
        return 0xFF12081E;
    }

    public static int getKnobColor() {
        if (theme.is("Светлая")) return 0xFFF8F6FB;
        return 0xFFFFFFFF;
    }

    public static int getKnobOffColor() {
        if (theme.is("Светлая")) return 0xFFAEA5BF;
        if (theme.is("Серая")) return 0xFFBDB6C7;
        if (theme.is("Midnight")) return 0xFFE8E4F8;
        if (theme.is("Кастом")) return mix(0xFFE0D8F0, getAccentColor(), 0.10f);
        return 0xFFE0D8F0;
    }

    public static int getTrackOffColor() {
        if (theme.is("Светлая")) return 0xFFE4DDEC;
        if (theme.is("Серая")) return 0xFF333340;
        if (theme.is("Midnight")) return 0xFF22224A;
        if (theme.is("Кастом")) return mix(0xFF1C1030, getAccentColor(), 0.06f);
        return 0xFF1C1030;
    }

    public static int getModernElevationColor() {
        if (theme.is("Светлая")) return 0x18000000;
        return 0x44000000;
    }

    public static int getErrorColor() {
        if (theme.is("Светлая")) return 0xFFE63946;
        if (theme.is("Кастом")) return mix(0xFFFF5555, getAccentColor(), 0.12f);
        return 0xFFFF5555;
    }

    public static int getSuccessColor() {
        if (theme.is("Светлая")) return 0xFF2ECC71;
        if (theme.is("Кастом")) return mix(0xFF57D980, getAccentColor(), 0.12f);
        return 0xFF10b981;
    }

    public static int getOfflineColor() {
        if (theme.is("Светлая")) return 0xFFE74C3C;
        if (theme.is("Кастом")) return mix(0xFFCE5B72, getAccentColor(), 0.12f);
        return 0xFFCE5B72;
    }

    public static int getDestructiveDarkColor() {
        if (theme.is("Светлая")) return 0xFFC92A38;
        if (theme.is("Кастом")) return mix(0xFF7D3145, getAccentColor(), 0.08f);
        return 0xFF7D3145;
    }

    public static int getColor() {
        return getAccentColor();
    }

    private static int opaque(int color) {
        return (color & 0x00FFFFFF) | 0xFF000000;
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
    }

    private static int mix(int base, int accent, float factor) {
        factor = Math.max(0f, Math.min(1f, factor));
        int br = (base >> 16) & 0xFF;
        int bg = (base >> 8) & 0xFF;
        int bb = base & 0xFF;
        int ar = (accent >> 16) & 0xFF;
        int ag = (accent >> 8) & 0xFF;
        int ab = accent & 0xFF;
        int r = (int) (br + (ar - br) * factor);
        int g = (int) (bg + (ag - bg) * factor);
        int b = (int) (bb + (ab - bb) * factor);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}
