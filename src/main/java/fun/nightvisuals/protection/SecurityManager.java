package fun.nightvisuals.protection;

import com.google.gson.JsonObject;
import fun.nightvisuals.client.NightVisuals;

public class SecurityManager {

    public static boolean validateLoader() {
        if (NightVisuals.DEV_MODE) {
            System.out.println("[SecurityManager] DEV_MODE: loader validation bypassed");
            return true;
        }

        if (LoaderPayloadVerifier.hasSignedEnvelope()) {
            return true;
        }

        if (ProtectionProfile.isLegacyEnvAllowed() &&
                "true".equalsIgnoreCase(System.getenv("NIGHTVISUALS_LOADER"))) {
            return true;
        }

        try { Thread.sleep(500 + (long)(Math.random() * 1500)); } catch (InterruptedException ignored) {}
        Runtime.getRuntime().halt(1);
        return false;
    }

    public static boolean validateLicenseAndConfig() {
        if (NightVisuals.DEV_MODE) {
            ConfigFetcher.fetch();
            return true;
        }

        JsonObject config = AuthManager.getConfig();
        if (config == null) {
            System.err.println("[SecurityManager] Verified config is missing");
            return false;
        }

        return ConfigFetcher.setConfigFromLoader(config.toString());
    }

    private static void printSecurityMessage() {
        System.out.println("");
        System.out.println("NightVisuals requires the official loader.");
        System.out.println("Download: https://nightvisuals.fun");
        System.out.println("");
    }
}
