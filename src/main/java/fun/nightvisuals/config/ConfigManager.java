package fun.nightvisuals.config;

import com.google.gson.*;
import fun.nightvisuals.client.NightVisuals;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.hud.HudElement;
import fun.nightvisuals.settings.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class ConfigManager {

    private static final Logger LOGGER = LoggerFactory.getLogger("NightVisuals/ConfigManager");
    private static final Path CONFIG_DIR = Paths.get("C:", "nightvisuals", "configs");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final AtomicBoolean shutdownSaveTriggered = new AtomicBoolean(false);
    private static volatile boolean initialized = false;
    private static volatile boolean loadingConfig = false;

    public static String lastLoadedConfig = "None";

    private static void sendMessage(String text, Formatting color) {
        if (MinecraftClient.getInstance().player != null) {
            MinecraftClient.getInstance().player.sendMessage(
                    Text.literal("§8[§bNightVisuals§8] §f" + text).formatted(color),
                    false
            );
        }
    }

    public static void init() {
        try {
            if (!Files.exists(CONFIG_DIR)) {
                Files.createDirectories(CONFIG_DIR);
            }
            File latest = CONFIG_DIR.resolve("latest_session.nv").toFile();
            if (latest.exists()) {
                loadConfig("latest_session");
            }
            initialized = true;
        } catch (IOException e) {
            LOGGER.error("Failed to initialize config", e);
        }
    }

    public static List<String> getConfigList() {
        try (Stream<Path> stream = Files.exists(CONFIG_DIR) ? Files.list(CONFIG_DIR) : Stream.empty()) {
            if (!Files.exists(CONFIG_DIR)) return new ArrayList<>();
            return stream
                    .filter(path -> path.toString().endsWith(".nv"))
                    .map(path -> path.getFileName().toString().replace(".nv", ""))
                    .sorted(Comparator.naturalOrder())
                    .collect(Collectors.toList());
        } catch (IOException e) {
            return new ArrayList<>();
        }
    }

    public static void saveConfig(String name) {
        name = sanitizeConfigName(name);
        if (name.isEmpty()) return;

        saveConfigInternal(name);
        if (!name.equals("latest_session")) {
            sendMessage("Конфиг " + name + " успешно сохранен!", Formatting.GREEN);
        }
    }

    public static void saveAutoConfig() {
        saveConfigInternal("latest_session");
    }

    public static void requestAutoSave() {
        if (!initialized || loadingConfig) return;
        saveAutoConfig();
    }

    public static void saveOnShutdown() {
        if (shutdownSaveTriggered.compareAndSet(false, true)) {
            saveAutoConfig();
        }
    }

    private static void saveConfigInternal(String name) {
        name = sanitizeConfigName(name);
        if (name.isEmpty()) return;

        JsonObject json = new JsonObject();

        try {
            Files.createDirectories(CONFIG_DIR);
        } catch (IOException e) {
            LOGGER.error("Failed to create config directory", e);
            return;
        }

        JsonObject modulesJson = new JsonObject();
        for (Module m : ModuleManager.modules) {
            JsonObject moduleJson = new JsonObject();
            moduleJson.addProperty("enabled", m.isPersistedEnabled());
            moduleJson.addProperty("key", m.getKey());

            JsonObject settingsJson = new JsonObject();
            for (Setting<?> s : m.getSettings()) {
                writeSetting(settingsJson, s);
            }
            moduleJson.add("settings", settingsJson);
            modulesJson.add(m.getName(), moduleJson);
        }
        json.add("modules", modulesJson);

        JsonObject hudJson = new JsonObject();
        for (HudElement element : NightVisuals.hudElements) {
            JsonObject elJson = new JsonObject();
            elJson.addProperty("x", element.getX());
            elJson.addProperty("y", element.getY());
            hudJson.add(element.getName(), elJson);
        }
        json.add("hud_elements", hudJson);

        try (Writer writer = new FileWriter(CONFIG_DIR.resolve(name + ".nv").toFile())) {
            GSON.toJson(json, writer);
        } catch (IOException e) {
            LOGGER.error("Failed to save config '{}'", name, e);
        }
    }

    public static void loadConfig(String name) {
        name = sanitizeConfigName(name);
        if (name.isEmpty()) return;

        File configFile = CONFIG_DIR.resolve(name + ".nv").toFile();
        if (!configFile.exists()) return;

        loadingConfig = true;
        try (Reader reader = new FileReader(configFile)) {
            JsonObject json = GSON.fromJson(reader, JsonObject.class);

            if (json.has("modules")) {
                JsonObject mJs = json.getAsJsonObject("modules");
                for (Module m : ModuleManager.modules) {
                    try {
                        JsonObject data = mJs.has(m.getName()) ? mJs.getAsJsonObject(m.getName()) : null;

                        m.setKey(data != null && data.has("key") ? data.get("key").getAsInt() : 0);

                        JsonObject sJs = data != null && data.has("settings") ? data.getAsJsonObject("settings") : null;
                        for (Setting<?> s : m.getSettings()) {
                            JsonElement resolvedSettingValue = findSettingValue(m.getName(), s, sJs);
                            if (resolvedSettingValue != null) {
                                applySettingValue(s, resolvedSettingValue);
                            } else {
                                resetSettingToDefault(s);
                            }
                        }

                        boolean shouldBeEnabled = data != null && data.has("enabled") && data.get("enabled").getAsBoolean();
                        m.restoreEnabledState(shouldBeEnabled);
                    } catch (Exception moduleException) {
                        LOGGER.error("Failed to restore module state for {}", m.getName(), moduleException);
                    }
                }
            }

            if (json.has("hud_elements")) {
                JsonObject hudJson = json.getAsJsonObject("hud_elements");
                for (HudElement element : NightVisuals.hudElements) {
                    JsonObject elJson = findHudElementJson(hudJson, element);
                    if (elJson != null) {
                        element.setX(elJson.get("x").getAsInt());
                        element.setY(elJson.get("y").getAsInt());
                    }
                }
            }
            lastLoadedConfig = name;
            if (!name.equals("latest_session")) {
                sendMessage("Конфиг " + name + " загружен.", Formatting.AQUA);
            }
        } catch (Exception e) {
            LOGGER.error("Failed to load config '{}'", name, e);
        } finally {
            loadingConfig = false;
        }
    }

    private static void writeSetting(JsonObject settingsJson, Setting<?> setting) {
        switch (setting) {
            case BooleanSetting bs -> settingsJson.addProperty(setting.getName(), bs.get());
            case NumberSetting ns -> settingsJson.addProperty(setting.getName(), ns.getValue());
            case ModeSetting ms -> settingsJson.addProperty(setting.getName(), ms.getMode());
            case ColorSetting cs -> settingsJson.addProperty(setting.getName(), cs.getColor());
            case KeybindSetting ks -> settingsJson.addProperty(setting.getName(), ks.getKey());
            case SizeSetting ss -> settingsJson.addProperty(setting.getName(), ss.getLevel());
            case StringSetting str -> settingsJson.addProperty(setting.getName(), str.get());
            case MultiBooleanSetting multi -> {
                JsonArray values = new JsonArray();
                for (String value : multi.getValue()) {
                    values.add(value);
                }
                settingsJson.add(setting.getName(), values);
            }
            default -> {}
        }
    }

    private static void applySettingValue(Setting<?> setting, JsonElement value) {
        switch (setting) {
            case BooleanSetting bs -> bs.set(value.getAsBoolean());
            case NumberSetting ns -> ns.setValue(value.getAsFloat());
            case ModeSetting ms -> ms.setMode(value.getAsString());
            case ColorSetting cs -> cs.setColor(value.getAsInt());
            case KeybindSetting ks -> ks.setKey(value.getAsInt());
            case SizeSetting ss -> ss.setValue(value.getAsInt());
            case StringSetting str -> str.set(value.getAsString());
            case MultiBooleanSetting multi -> {
                multi.getValue().clear();
                if (value.isJsonArray()) {
                    for (JsonElement entry : value.getAsJsonArray()) {
                        multi.getValue().add(entry.getAsString());
                    }
                }
            }
            default -> {}
        }
    }

    private static JsonElement findSettingValue(String moduleName, Setting<?> setting, JsonObject settingsJson) {
        if (settingsJson == null) {
            return null;
        }

        if (settingsJson.has(setting.getName())) {
            return settingsJson.get(setting.getName());
        }

        for (String alias : getSettingAliases(moduleName, setting.getName())) {
            if (settingsJson.has(alias)) {
                return settingsJson.get(alias);
            }
        }

        return null;
    }

    private static List<String> getSettingAliases(String moduleName, String settingName) {
        if ("Predictions".equals(moduleName)) {
            return switch (settingName) {
                case "Цвет (начало)" -> List.of("Цвет начала");
                case "Цвет (конец)" -> List.of("Цвет конца");
                case "Цвет начала" -> List.of("Цвет (начало)");
                case "Цвет конца" -> List.of("Цвет (конец)");
                default -> Collections.emptyList();
            };
        }

        return Collections.emptyList();
    }

    private static JsonObject findHudElementJson(JsonObject hudJson, HudElement element) {
        for (String key : getHudAliases(element.getName())) {
            if (hudJson.has(key) && hudJson.get(key).isJsonObject()) {
                return hudJson.getAsJsonObject(key);
            }
        }
        return null;
    }

    private static List<String> getHudAliases(String elementName) {
        if ("ArmorHud".equals(elementName)) {
            List<String> aliases = new ArrayList<>();
            aliases.add("ArmorHud");
            aliases.add("ArmorHUD");
            return aliases;
        }
        return Collections.singletonList(elementName);
    }

    private static String sanitizeConfigName(String name) {
        if (name == null) return "";

        return name.trim()
                .replaceAll("[\\\\/:*?\"<>|]", "_")
                .replaceAll("\\.+$", "")
                .replaceAll("\\s+$", "");
    }

    private static void resetSettingToDefault(Setting<?> setting) {
        switch (setting) {
            case BooleanSetting bs -> bs.set((Boolean) setting.getDefaultValue());
            case NumberSetting ns -> ns.setValue((Float) setting.getDefaultValue());
            case ModeSetting ms -> ms.setMode((String) setting.getDefaultValue());
            case ColorSetting cs -> cs.setColor((Integer) setting.getDefaultValue());
            case KeybindSetting ks -> ks.setKey((Integer) setting.getDefaultValue());
            case SizeSetting ss -> ss.setValue((Integer) setting.getDefaultValue());
            case StringSetting str -> str.set((String) setting.getDefaultValue());
            case MultiBooleanSetting multi -> {
                multi.getValue().clear();
                Object defaultVal = setting.getDefaultValue();
                if (defaultVal instanceof List<?> list) {
                    for (Object item : list) {
                        if (item instanceof String s) {
                            multi.getValue().add(s);
                        }
                    }
                }
            }
            default -> setting.resetToDefault();
        }
    }

    public static void deleteConfig(String name) {
        name = sanitizeConfigName(name);
        if (name.isEmpty()) return;

        try {
            if (Files.deleteIfExists(CONFIG_DIR.resolve(name + ".nv"))) {
                if (lastLoadedConfig.equals(name)) lastLoadedConfig = "None";
                sendMessage("Конфиг " + name + " удален.", Formatting.RED);
            }
        } catch (IOException e) {
            LOGGER.error("Failed to delete config '{}'", name, e);
        }
    }

    public static void registerShutdownHook() {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            LOGGER.info("Saving session before shutdown...");
            saveOnShutdown();
        }));
    }
}
