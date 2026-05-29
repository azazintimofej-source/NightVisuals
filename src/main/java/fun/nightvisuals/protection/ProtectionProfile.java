package fun.nightvisuals.protection;

public final class ProtectionProfile {

    private static final boolean DEV_MODE =
            Boolean.parseBoolean(System.getProperty("nightvisuals.dev", "true")) ||
                    !"false".equalsIgnoreCase(System.getenv("NIGHTVISUALS_DEV"));

    private static final boolean LEGACY_ENV_ALLOWED =
            DEV_MODE ||
                    Boolean.parseBoolean(System.getProperty("nightvisuals.allowLegacyEnv", "false")) ||
                    "true".equalsIgnoreCase(System.getenv("NIGHTVISUALS_ALLOW_LEGACY_ENV"));

    private ProtectionProfile() {
    }

    public static boolean isDevMode() {
        return DEV_MODE;
    }

    public static boolean isLegacyEnvAllowed() {
        return LEGACY_ENV_ALLOWED;
    }
}
