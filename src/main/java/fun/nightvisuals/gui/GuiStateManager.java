package fun.nightvisuals.gui;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleManager;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class GuiStateManager {
    private static final Path SAVE_PATH = Paths.get("C:/nightvisuals/data/gui_state.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static State cachedState;

    private GuiStateManager() {}

    public static State getState() {
        if (cachedState == null) {
            cachedState = loadInternal();
        }
        return cachedState.copy();
    }

    public static void saveState(State state) {
        if (state == null) {
            return;
        }
        cachedState = state.copy();
        try {
            Files.createDirectories(SAVE_PATH.getParent());
            JsonObject json = new JsonObject();
            json.addProperty("activeView", cachedState.activeView);
            json.addProperty("selectedCategory", cachedState.selectedCategory);
            json.addProperty("settingsPanelVisible", cachedState.settingsPanelVisible);
            if (cachedState.settingsModuleName != null && !cachedState.settingsModuleName.isEmpty()) {
                json.addProperty("settingsModuleName", cachedState.settingsModuleName);
            }
            Files.writeString(SAVE_PATH, GSON.toJson(json), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    public static Module findModuleByName(String moduleName) {
        if (moduleName == null || moduleName.isEmpty()) {
            return null;
        }
        for (Module module : ModuleManager.modules) {
            if (moduleName.equalsIgnoreCase(module.getName())) {
                return module;
            }
        }
        return null;
    }

    private static State loadInternal() {
        State fallback = new State();
        if (!Files.exists(SAVE_PATH)) {
            return fallback;
        }

        try (Reader reader = Files.newBufferedReader(SAVE_PATH, StandardCharsets.UTF_8)) {
            JsonObject json = new JsonParser().parse(reader).getAsJsonObject();
            State state = new State();
            if (json.has("activeView")) {
                state.activeView = json.get("activeView").getAsString();
            }
            if (json.has("selectedCategory")) {
                state.selectedCategory = json.get("selectedCategory").getAsString();
            }
            if (json.has("settingsPanelVisible")) {
                state.settingsPanelVisible = json.get("settingsPanelVisible").getAsBoolean();
            }
            if (json.has("settingsModuleName")) {
                state.settingsModuleName = json.get("settingsModuleName").getAsString();
            }
            return state;
        } catch (Exception ignored) {
            return fallback;
        }
    }

    public static final class State {
        public String activeView = CsGUI.ActiveView.MODULES.name();
        public String selectedCategory = Module.Category.VISUALS.name();
        public boolean settingsPanelVisible = false;
        public String settingsModuleName;

        public State copy() {
            State copy = new State();
            copy.activeView = activeView;
            copy.selectedCategory = selectedCategory;
            copy.settingsPanelVisible = settingsPanelVisible;
            copy.settingsModuleName = settingsModuleName;
            return copy;
        }
    }
}
