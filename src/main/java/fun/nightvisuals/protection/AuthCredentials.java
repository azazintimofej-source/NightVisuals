package fun.nightvisuals.protection;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fun.nightvisuals.protection.utils.XorUtil;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.nio.file.Files;
import java.nio.file.Paths;

public class AuthCredentials {

    private static final String DATA_PATH = System.getenv("APPDATA") +
            "\\nightvisuals\\auth.json";
    private static String username = "";
    private static String password = "";

    public static void load() {
        try {
            File file = new File(DATA_PATH);
            if (!file.exists()) return;

            JsonObject json = JsonParser.parseReader(new FileReader(file)).getAsJsonObject();

            if (json.has("username")) {
                username = json.get("username").getAsString();
            }

            if (json.has("password")) {
                String encryptedPass = json.get("password").getAsString();
                password = XorUtil.xorWithKey(encryptedPass, HWIDUtils.getHWID());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void save(String user, String pass) {
        try {
            username = user;
            password = pass;
            Files.createDirectories(Paths.get("C:/nightvisuals/data"));

            JsonObject json = new JsonObject();
            json.addProperty("username", username);

            String encryptedPass = XorUtil.xorWithKey(pass, HWIDUtils.getHWID());
            json.addProperty("password", encryptedPass);

            try (FileWriter writer = new FileWriter(DATA_PATH)) {
                writer.write(json.toString());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static String getUsername() {
        return username;
    }

    public static String getPassword() {
        return password;
    }

    public static boolean hasCredentials() {
        return !username.isEmpty() && !password.isEmpty();
    }
}