package fun.nightvisuals.commands;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class CommandRenamerManager {

    private static final Logger LOGGER = LoggerFactory.getLogger("NightVisuals/CommandRenamer");
    private static final Path SAVE_PATH = Paths.get("C:/nightvisuals/data/command_renamer.json");
    private static final Map<String, String> aliases = new LinkedHashMap<>();
    private static final Map<Character, Character> layoutMap = new HashMap<>();

    static {
        //noinspection SpellCheckingInspection
        mapLayout("qwertyuiop[]asdfghjkl;'zxcvbnm,./",
                "йцукенгшщзхъфывапролджэячсмитьбю.");
        //noinspection SpellCheckingInspection
        mapLayout("QWERTYUIOP{}ASDFGHJKL:\"ZXCVBNM<>?",
                "ЙЦУКЕНГШЩЗХЪФЫВАПРОЛДЖЭЯЧСМИТЬБЮ,");
    }

    public static void load() {
        try {
            Files.createDirectories(SAVE_PATH.getParent());
            if (!Files.exists(SAVE_PATH)) {
                setDefaults();
                save();
                return;
            }

            String json = Files.readString(SAVE_PATH, StandardCharsets.UTF_8);
            JsonElement root = JsonParser.parseString(json);

            aliases.clear();
            if (root.isJsonObject()) {
                JsonObject object = root.getAsJsonObject();
                for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
                    aliases.put(entry.getKey(), entry.getValue().getAsString());
                }
            }

            if (aliases.isEmpty()) {
                setDefaults();
                save();
            }
        } catch (Exception e) {
            LOGGER.error("Failed to load command renamer config", e);
            setDefaults();
        }
    }

    public static void save() {
        try {
            Files.createDirectories(SAVE_PATH.getParent());

            JsonObject object = new JsonObject();
            for (Map.Entry<String, String> entry : aliases.entrySet()) {
                object.addProperty(entry.getKey(), entry.getValue());
            }

            Files.writeString(
                    SAVE_PATH,
                    new GsonBuilder().setPrettyPrinting().create().toJson(object),
                    StandardCharsets.UTF_8
            );
        } catch (Exception e) {
            LOGGER.error("Failed to save command renamer config", e);
        }
    }

    public static String remap(String message) {
        if (message == null || message.isBlank()) {
            return message;
        }

        String stripped = message.stripLeading();

        String aliased = tryAlias(stripped);
        if (aliased != null) {
            return aliased;
        }

        if (stripped.startsWith(".") && stripped.length() > 1) {
            ParsedCommand parsed = parseDotCommand(stripped);
            if (parsed != null) {
                return "/" + convertLayout(parsed.commandPart()) + convertLayout(parsed.suffix());
            }
        }

        if (stripped.startsWith("/") && stripped.length() > 1) {
            String withoutSlash = stripped.substring(1);
            String[] parts = withoutSlash.split(" ", 2);
            String commandName = parts[0];
            String args = parts.length > 1 ? " " + parts[1] : "";

            if (commandName.isEmpty()) return stripped;

            if (containsCyrillic(commandName)) {
                if (dispatcherHasCommand(commandName)) {
                    return stripped;
                }

                String converted = convertLayout(commandName);

                if (!converted.equals(commandName)) {
                    return "/" + converted + args;
                }
            }

            return stripped;
        }

        return message;
    }

    private static String tryAlias(String message) {
        for (Map.Entry<String, String> entry : aliases.entrySet()) {
            String alias = entry.getKey();
            String target = entry.getValue();

            if (message.equalsIgnoreCase(alias)) {
                return target;
            }

            if (message.length() > alias.length()
                    && message.regionMatches(true, 0, alias, 0, alias.length())
                    && Character.isWhitespace(message.charAt(alias.length()))) {
                String suffix = message.substring(alias.length());
                return target + (shouldConvertArgs(suffix) ? convertLayout(suffix) : suffix);
            }

            if (alias.startsWith(".") && message.startsWith("/")) {
                String aliasBody = alias.substring(1);
                String msgBody = message.substring(1);

                String[] msgParts = msgBody.split(" ", 2);
                if (msgParts[0].equalsIgnoreCase(aliasBody)) {
                    String args = msgParts.length > 1 ? " " + msgParts[1] : "";
                    return target + (shouldConvertArgs(args) ? convertLayout(args) : args);
                }
            }
        }
        return null;
    }

    private static boolean shouldConvertArgs(String args) {
        if (args == null || args.isBlank()) return false;

        boolean hasCyrillic = false;
        boolean hasLatin = false;

        for (int i = 0; i < args.length(); i++) {
            char c = args.charAt(i);
            if (Character.isLetter(c)) {
                Character.UnicodeBlock block = Character.UnicodeBlock.of(c);
                if (block == Character.UnicodeBlock.CYRILLIC) {
                    hasCyrillic = true;
                } else if (block == Character.UnicodeBlock.BASIC_LATIN) {
                    hasLatin = true;
                }
            }
        }

        return hasCyrillic && !hasLatin;
    }

    private static boolean containsCyrillic(String text) {
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.UnicodeBlock.of(c) == Character.UnicodeBlock.CYRILLIC) {
                return true;
            }
        }
        return false;
    }

    private static boolean dispatcherHasCommand(String name) {
        try {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc == null) return false;
            ClientPlayNetworkHandler handler = mc.getNetworkHandler();
            if (handler == null) return false;

            CommandDispatcher<?> dispatcher = null;

            try {
                dispatcher = handler.getCommandDispatcher();
            } catch (Throwable ignored) {
                for (java.lang.reflect.Method m : handler.getClass().getMethods()) {
                    if (m.getParameterCount() == 0
                            && CommandDispatcher.class.isAssignableFrom(m.getReturnType())) {
                        Object obj = m.invoke(handler);
                        if (obj instanceof CommandDispatcher<?>) {
                            dispatcher = (CommandDispatcher<?>) obj;
                        }
                        break;
                    }
                }
            }

            if (dispatcher == null) return false;

            String nameLower = name.toLowerCase(Locale.ROOT);
            for (CommandNode<?> child : dispatcher.getRoot().getChildren()) {
                if (child.getName().toLowerCase(Locale.ROOT).equals(nameLower)) {
                    return true;
                }
            }
        } catch (Throwable t) {
        }
        return false;
    }

    private static void setDefaults() {
        aliases.clear();
        aliases.put(".фр", "/ah");
    }

    private static ParsedCommand parseDotCommand(String message) {
        if (!message.startsWith(".")) return null;

        int index = 1;
        while (index < message.length() && Character.isWhitespace(message.charAt(index))) {
            index++;
        }

        int commandStart = index;
        while (index < message.length() && !Character.isWhitespace(message.charAt(index))) {
            index++;
        }

        if (commandStart == index) return null;

        String commandPart = message.substring(commandStart, index);
        String suffix = index < message.length() ? message.substring(index) : "";
        return new ParsedCommand(commandPart, suffix);
    }

    private static String convertLayout(String text) {
        if (text == null || text.isEmpty()) return text;
        StringBuilder converted = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            converted.append(layoutMap.getOrDefault(text.charAt(i), text.charAt(i)));
        }
        return converted.toString();
    }

    private static void mapLayout(String english, String russian) {
        int length = Math.min(english.length(), russian.length());
        for (int i = 0; i < length; i++) {
            layoutMap.put(russian.charAt(i), english.charAt(i));
        }
    }

    private record ParsedCommand(String commandPart, String suffix) {
    }
}