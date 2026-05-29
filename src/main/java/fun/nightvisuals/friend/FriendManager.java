package fun.nightvisuals.friend;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class FriendManager {

    private static final Logger LOGGER = LoggerFactory.getLogger("NightVisuals/FriendManager");
    private static final List<String> friends = new ArrayList<>();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path savePath = Paths.get("C:/nightvisuals/data/friends.json");

    public static List<String> getFriends() {
        return friends;
    }

    public static boolean isFriend(String name) {
        return friends.stream().anyMatch(f -> f.equalsIgnoreCase(name));
    }

    public static void addFriend(String name) {
        if (name == null || name.isBlank()) return;
        if (!isFriend(name)) {
            friends.add(name);
            save();
        }
    }

    public static void removeFriend(String name) {
        friends.removeIf(f -> f.equalsIgnoreCase(name));
        save();
    }

    public static void load() {
        try {
            if (!Files.exists(savePath)) return;
            try (Reader r = new FileReader(savePath.toFile())) {
                Type type = new TypeToken<List<String>>(){}.getType();
                List<String> loaded = GSON.fromJson(r, type);
                if (loaded != null) {
                    friends.clear();
                    friends.addAll(loaded);
                }
            }
        } catch (Exception e) {
            LOGGER.error("Failed to load friends", e);
        }
    }

    private static void save() {
        try {
            Files.createDirectories(savePath.getParent());
            try (Writer w = new FileWriter(savePath.toFile())) {
                GSON.toJson(friends, w);
            }
        } catch (Exception e) {
            LOGGER.error("Failed to save friends", e);
        }
    }
}