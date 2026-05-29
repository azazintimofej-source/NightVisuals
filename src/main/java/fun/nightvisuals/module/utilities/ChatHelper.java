package fun.nightvisuals.module.utilities;

import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.settings.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;

@ModuleRegister(name = "ChatHelper", description = "Подсвечивает сообщения с твоим ником", category = Module.Category.UTILITIES)
public class ChatHelper extends Module {

    public static ModeSetting highlightMode = new ModeSetting("Режим", "Цвет",
            "Цвет", "Жирный", "Цвет + Жирный");

    public static ColorSetting highlightColor = new ColorSetting("Цвет подсветки", 0xFFFF5555);

    public static BooleanSetting highlightSelf = new BooleanSetting("Подсвечивать свой ник", true);
    
    public static BooleanSetting customWords = new BooleanSetting("Доп. слова", false);
    public static ListSetting keywords = new ListSetting("Слова");

    public static BooleanSetting vipPlayers = new BooleanSetting("VIP игроки", false);
    public static ListSetting vipList = new ListSetting("Список VIP");
    public static ModeSetting vipMode = new ModeSetting("VIP режим", "Цвет",
            "Цвет", "Жирный", "Цвет + Жирный");
    public static ColorSetting vipColor = new ColorSetting("VIP цвет", 0xFFFFD700);

    public ChatHelper() {
        keywords.setVisible(() -> customWords.getValue());
        vipList.setVisible(() -> vipPlayers.getValue());
        vipMode.setVisible(() -> vipPlayers.getValue());
        vipColor.setVisible(() -> vipPlayers.getValue());
        addSettings(highlightMode, highlightColor, highlightSelf, customWords, keywords,
                vipPlayers, vipList, vipMode, vipColor);
    }

    public Text process(Text original) {
        if (!isEnabled()) return original;

        String raw = original.getString().toLowerCase();

        boolean matched = false;
        boolean isVip = false;

        if (vipPlayers.get()) {
            for (String vipName : vipList.get()) {
                if (vipName != null && !vipName.trim().isEmpty()) {
                    String lowerVip = vipName.toLowerCase().trim();
                    if (raw.startsWith("<" + lowerVip + ">") || 
                        raw.startsWith(lowerVip + ":") ||
                        raw.startsWith(lowerVip + " ")) {
                        matched = true;
                        isVip = true;
                        break;
                    }
                }
            }
        }

        if (!matched && highlightSelf.get()) {
            String playerName = getOwnNick();
            if (playerName != null && raw.contains(playerName.toLowerCase())) {
                matched = true;
            }
        }

        if (!matched && customWords.get()) {
            for (String word : keywords.get()) {
                if (word != null && raw.contains(word.toLowerCase())) {
                    matched = true;
                    break;
                }
            }
        }

        if (!matched) return original;

        return applyStyle(original, isVip);
    }

    private Text applyStyle(Text original, boolean isVip) {
        String mode = isVip ? vipMode.getMode() : highlightMode.getMode();
        int color = (isVip ? vipColor.getColor() : highlightColor.getColor()) & 0x00FFFFFF;

        net.minecraft.text.MutableText result = original.copyContentOnly()
                .setStyle(buildStyle(original.getStyle(), mode, color));

        for (Text sibling : original.getSiblings()) {
            result.append(applyStyle(sibling, isVip));
        }

        return result;
    }

    private Style buildStyle(Style base, String mode, int color) {
        return switch (mode) {
            case "Жирный" -> base.withBold(true);
            case "Цвет + Жирный" -> base.withColor(TextColor.fromRgb(color)).withBold(true);
            default -> base.withColor(TextColor.fromRgb(color));
        };
    }

    private String getOwnNick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return null;
        return mc.player.getName().getString();
    }
}