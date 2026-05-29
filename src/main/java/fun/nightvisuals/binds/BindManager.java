package fun.nightvisuals.binds;

import com.google.gson.*;
import net.minecraft.client.MinecraftClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.*;
import java.util.*;

public class BindManager {

    private static final Logger LOGGER = LoggerFactory.getLogger("NightVisuals/BindManager");

    public static class CommandBind {
        public String command;
        public int key;

        public CommandBind(String command, int key) {
            this.command = command;
            this.key = key;
        }
    }

    private static final List<CommandBind> binds = new ArrayList<>();
    private static final Set<Integer> heldKeys = new HashSet<>();
    private static final Path SAVE_PATH = Paths.get("C:/nightvisuals/data/binds.json");

    public static List<CommandBind> getBinds() { return binds; }

    public static void add(String command, int key) {
        binds.add(new CommandBind(command, key));
        save();
    }

    public static void remove(int index) {
        if (index >= 0 && index < binds.size()) {
            binds.remove(index);
            save();
        }
    }

    public static void load() {
        try {
            if (!Files.exists(SAVE_PATH)) return;
            String json = new String(Files.readAllBytes(SAVE_PATH));
            JsonArray arr = JsonParser.parseString(json).getAsJsonArray();
            binds.clear();
            for (JsonElement el : arr) {
                JsonObject obj = el.getAsJsonObject();
                String cmd = obj.get("command").getAsString();
                int key = obj.get("key").getAsInt();
                binds.add(new CommandBind(cmd, key));
            }
        } catch (Exception e) {
            LOGGER.error("Failed to load binds", e);
        }
    }

    public static void save() {
        try {
            Files.createDirectories(SAVE_PATH.getParent());
            JsonArray arr = new JsonArray();
            for (CommandBind b : binds) {
                JsonObject obj = new JsonObject();
                obj.addProperty("command", b.command);
                obj.addProperty("key", b.key);
                arr.add(obj);
            }
            Files.write(SAVE_PATH, new GsonBuilder().setPrettyPrinting().create().toJson(arr).getBytes());
        } catch (Exception e) {
            LOGGER.error("Failed to save binds", e);
        }
    }

    public static void onKeyRelease(int key) {
        heldKeys.remove(key);
    }

    public static void onKey(int key) {
        if (heldKeys.contains(key)) return;
        heldKeys.add(key);
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.currentScreen != null) return;
        for (CommandBind b : binds) {
            if (b.key == key) {
                String cmd = b.command;
                if (cmd.startsWith("/")) {
                    mc.player.networkHandler.sendChatCommand(cmd.substring(1));
                } else {
                    mc.player.networkHandler.sendChatMessage(cmd);
                }
            }
        }
    }
}