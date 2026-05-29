package fun.nightvisuals.protection;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public class ConfigFetcher {

    private static JsonObject cachedConfig = null;

    public static final boolean DEV_MODE = ProtectionProfile.isDevMode();

    public static boolean setConfigFromLoader(String jsonConfig) {
        if (jsonConfig == null || jsonConfig.trim().isEmpty()) {
            System.err.println("[ConfigFetcher] Config string from loader is empty");
            return false;
        }

        System.out.println("[ConfigFetcher] Raw config: " + jsonConfig.substring(0, Math.min(100, jsonConfig.length())));
        try {
            cachedConfig = JsonParser.parseString(jsonConfig).getAsJsonObject();
            System.out.println("[ConfigFetcher] Config successfully loaded from loader (" + cachedConfig.size() + " props)");
            return true;
        } catch (Exception e) {
            System.err.println("[ConfigFetcher] Failed to parse config from loader: " + e.getMessage());
            return false;
        }
    }

    public static boolean fetch() {
        if (!DEV_MODE) return false;

        System.out.println("[ConfigFetcher] fetch() started (DEV_MODE)");
        cachedConfig = new JsonObject();

        cachedConfig.addProperty("blockOverlay", true);
        cachedConfig.addProperty("customWorld", true);
        cachedConfig.addProperty("fullBright", true);
        cachedConfig.addProperty("hitSounds", true);
        cachedConfig.addProperty("itemPhysics", true);
        cachedConfig.addProperty("noRender", true);
        cachedConfig.addProperty("selfTime", true);
        cachedConfig.addProperty("selfWeather", true);
        cachedConfig.addProperty("swingAnimation", true);
        cachedConfig.addProperty("zoom", true);
        cachedConfig.addProperty("chinaHat", true);
        cachedConfig.addProperty("accessories", true);
        cachedConfig.addProperty("guiParticles", true);
        cachedConfig.addProperty("hitColor", true);
        cachedConfig.addProperty("hitParticles", true);
        cachedConfig.addProperty("jumpCircles", true);
        cachedConfig.addProperty("moveEffects", true);
        cachedConfig.addProperty("predictions", true);
        cachedConfig.addProperty("targetESP", true);
        cachedConfig.addProperty("trails", true);
        cachedConfig.addProperty("autoRespawn", true);
        cachedConfig.addProperty("autoSprint", true);
        cachedConfig.addProperty("cooldowns", true);
        cachedConfig.addProperty("fastSwap", true);
        cachedConfig.addProperty("ftHelper", true);
        cachedConfig.addProperty("itemScroller", true);
        cachedConfig.addProperty("optimization", true);
        cachedConfig.addProperty("armorHUD", true);
        cachedConfig.addProperty("arrayList", true);
        cachedConfig.addProperty("hotBar", true);
        cachedConfig.addProperty("hotKeys", true);
        cachedConfig.addProperty("inventoryHUD", true);
        cachedConfig.addProperty("potions", true);
        cachedConfig.addProperty("targetHUD", true);
        cachedConfig.addProperty("watermark", true);
        cachedConfig.addProperty("coords", true);
        cachedConfig.addProperty("crosshair", true);
        cachedConfig.addProperty("itemESP", true);
        cachedConfig.addProperty("chatHighlighter", true);
        cachedConfig.addProperty("itemESP", true);

        System.out.println("[ConfigFetcher] DEV_MODE: all features enabled (" + cachedConfig.size() + " props)");
        return true;
    }

    public static boolean getBool(String key) {
        if (cachedConfig == null || !cachedConfig.has(key)) return false;
        try { return cachedConfig.get(key).getAsBoolean(); }
        catch (Exception e) { return false; }
    }

    public static int getInt(String key, int def) {
        if (cachedConfig == null || !cachedConfig.has(key)) return def;
        try { return cachedConfig.get(key).getAsInt(); }
        catch (Exception e) { return def; }
    }

    public static String getString(String key, String def) {
        if (cachedConfig == null || !cachedConfig.has(key)) return def;
        try { return cachedConfig.get(key).getAsString(); }
        catch (Exception e) { return def; }
    }

    public static boolean isLoaded() {
        return cachedConfig != null;
    }

    public static JsonObject getConfig() {
        return cachedConfig;
    }
}
