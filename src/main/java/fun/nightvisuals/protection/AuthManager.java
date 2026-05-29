package fun.nightvisuals.protection;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

public class AuthManager {

    private static AuthData cachedAuth = null;
    private static boolean initialized = false;
    private static final Gson gson = new Gson();

    public static class AuthData {
        public String username;
        public String hwid;
        public long subscriptionUntil;
        public String role;
        public JsonObject config;

        public boolean isValid() {
            boolean valid = username != null && !username.isEmpty() &&
                    subscriptionUntil > System.currentTimeMillis();
            System.out.println("[AuthData] isValid() = " + valid +
                    " (sub=" + subscriptionUntil + ", now=" + System.currentTimeMillis() + ")");
            return valid;
        }

        public boolean hasSubscription() {
            return subscriptionUntil > System.currentTimeMillis();
        }
    }

    public static boolean initFromEnv() {
        System.out.println("[AuthManager] initFromEnv() started");

        if (initialized) {
            System.out.println("[AuthManager] Already initialized");
            return cachedAuth != null && cachedAuth.isValid();
        }

        try {
            LoaderPayloadVerifier.VerifiedPayload signedPayload = LoaderPayloadVerifier.verifyFromEnv();
            if (signedPayload != null) {
                cachedAuth = fromSignedPayload(signedPayload);
                initialized = true;
                System.out.println("[AuthManager] Signed loader payload accepted for user " + cachedAuth.username);
                return cachedAuth.isValid();
            }

            if (!ProtectionProfile.isLegacyEnvAllowed()) {
                System.err.println("[AuthManager] Unsigned loader env rejected");
                printSecurityMessage();
                initialized = true;
                return false;
            }

            boolean legacyOk = initLegacyEnv();
            initialized = true;
            return legacyOk;
        } catch (Exception e) {
            System.err.println("[AuthManager] initFromEnv() crashed");
            e.printStackTrace();
            initialized = true;
            return false;
        }
    }

    public static boolean authenticateDev(String username, String password, String hwid) {
        System.out.println("[AuthManager] DEV_MODE: bypassing auth");

        cachedAuth = new AuthData();
        cachedAuth.username = username;
        cachedAuth.hwid = hwid;
        cachedAuth.subscriptionUntil = Long.MAX_VALUE;
        cachedAuth.role = "developer";

        initialized = true;
        return true;
    }

    public static AuthData getAuthData() { return cachedAuth; }
    public static JsonObject getConfig() { return cachedAuth != null ? cachedAuth.config : null; }
    public static boolean isValid() { return cachedAuth != null && cachedAuth.isValid(); }
    public static boolean hasSubscription() { return cachedAuth != null && cachedAuth.hasSubscription(); }
    public static String getUsername() { return cachedAuth != null ? cachedAuth.username : null; }
    public static String getHWID() { return cachedAuth != null ? cachedAuth.hwid : null; }
    public static boolean isInitialized() { return initialized; }

    private static AuthData fromSignedPayload(LoaderPayloadVerifier.VerifiedPayload payload) {
        AuthData authData = new AuthData();
        authData.username = payload.username;
        authData.hwid = payload.hwid;
        authData.subscriptionUntil = payload.subscriptionUntil;
        authData.role = payload.role;
        authData.config = payload.config;
        return authData;
    }

    private static boolean initLegacyEnv() {
        String loaderVar = System.getenv("NIGHTVISUALS_LOADER");
        String username = System.getenv("NIGHTVISUALS_USER");
        String hwid = System.getenv("NIGHTVISUALS_HWID");
        String subscription = System.getenv("NIGHTVISUALS_SUBSCRIPTION");
        String role = System.getenv("NIGHTVISUALS_ROLE");
        String configJson = System.getenv("NIGHTVISUALS_CONFIG");

        if (!"true".equalsIgnoreCase(loaderVar)) {
            System.out.println("[AuthManager] No legacy loader marker");
            printSecurityMessage();
            return false;
        }

        if (username == null || username.isEmpty() ||
                hwid == null || hwid.isEmpty() ||
                subscription == null || subscription.isEmpty() ||
                configJson == null || configJson.isEmpty()) {
            System.err.println("[AuthManager] Missing legacy env variables from loader");
            return false;
        }

        String actualHwid = NativeProtection.getHWID();
        if (actualHwid == null || actualHwid.isBlank()) {
            actualHwid = HWIDUtils.getHWID();
        }

        if (actualHwid == null || !hwid.equalsIgnoreCase(actualHwid)) {
            System.err.println("[AuthManager] Legacy HWID mismatch");
            return false;
        }

        cachedAuth = new AuthData();
        cachedAuth.username = username;
        cachedAuth.hwid = actualHwid.toUpperCase();
        cachedAuth.role = role != null && !role.isEmpty() ? role : "user";

        try {
            cachedAuth.subscriptionUntil = Long.parseLong(subscription);
        } catch (NumberFormatException e) {
            System.err.println("[AuthManager] Invalid subscription format: " + subscription);
            return false;
        }

        if (cachedAuth.subscriptionUntil <= System.currentTimeMillis()) {
            System.err.println("[AuthManager] Legacy subscription expired");
            return false;
        }

        try {
            cachedAuth.config = gson.fromJson(configJson, JsonObject.class);
        } catch (Exception e) {
            System.err.println("[AuthManager] Failed to parse legacy config JSON: " + e.getMessage());
            return false;
        }

        System.out.println("[AuthManager] Legacy env accepted. Update loader to NIGHTVISUALS_PAYLOAD/NIGHTVISUALS_SIGNATURE.");
        return cachedAuth.isValid();
    }

    private static void printSecurityMessage() {
        System.out.println("");
        System.out.println("NightVisuals requires the official loader.");
        System.out.println("Download: https://nightvisuals.fun");
        System.out.println("");
    }
}
