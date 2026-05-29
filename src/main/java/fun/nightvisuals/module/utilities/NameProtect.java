package fun.nightvisuals.module.utilities;

import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.settings.BooleanSetting;
import fun.nightvisuals.settings.StringSetting;
import net.minecraft.client.MinecraftClient;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@ModuleRegister(name = "NameProtect", description = "Скрывает настоящий никнейм", category = Module.Category.UTILITIES)
public class NameProtect extends Module {

    public static BooleanSetting customName = new BooleanSetting("Кастомное имя", false);
    public static StringSetting name = new StringSetting("Имя", "Player");

    private static final Pattern FORMATTING_CODE = Pattern.compile("§[0-9a-fk-orA-FK-OR]");

    public NameProtect() {
        name.setVisible(customName::get);
        addSettings(customName, name);
    }

    public static String getRealName() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            return mc.player.getGameProfile().getName();
        }
        return mc.getSession().getUsername();
    }

    public static String replace(String text) {
        if (text == null) return null;

        NameProtect module = ModuleManager.getModule(NameProtect.class);
        if (module == null || !module.isEnabled()) return text;

        String realName = getRealName();
        if (realName == null || realName.isEmpty()) return text;

        String stripped = FORMATTING_CODE.matcher(text).replaceAll("");
        if (!stripped.toLowerCase().contains(realName.toLowerCase())) return text;

        String fakeName = customName.get() ? name.getValue() : "nightvisuals.fun";
        Pattern namePattern = buildNamePattern(realName);

        Matcher m = namePattern.matcher(text);
        String colorPrefix = "";
        if (m.find()) {
            Matcher colorMatcher = Pattern.compile("§[0-9a-fA-F]").matcher(m.group());
            if (colorMatcher.find()) {
                colorPrefix = colorMatcher.group();
            }
        }

        return namePattern.matcher(text).replaceAll(Matcher.quoteReplacement(colorPrefix + fakeName));
    }

    public static String stripFormatting(String text) {
        return FORMATTING_CODE.matcher(text).replaceAll("");
    }

    public static Pattern buildNamePattern(String name) {
        StringBuilder sb = new StringBuilder("(?i)");
        String formatting = "(?:§[0-9a-fk-orA-FK-OR])*";
        for (int i = 0; i < name.length(); i++) {
            sb.append(Pattern.quote(String.valueOf(name.charAt(i))));
            if (i < name.length() - 1) {
                sb.append(formatting);
            }
        }
        return Pattern.compile(sb.toString());
    }
}