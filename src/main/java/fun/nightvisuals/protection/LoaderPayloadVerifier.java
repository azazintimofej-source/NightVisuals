package fun.nightvisuals.protection;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

public final class LoaderPayloadVerifier {

    private static final long MAX_CLOCK_SKEW_MS = 60_000L;
    private static final long MAX_ENVELOPE_TTL_MS = 15L * 60_000L;

    private LoaderPayloadVerifier() {
    }

    public static boolean hasSignedEnvelope() {
        String payload = System.getenv("NIGHTVISUALS_PAYLOAD");
        String signature = System.getenv("NIGHTVISUALS_SIGNATURE");
        return payload != null && !payload.isBlank() && signature != null && !signature.isBlank();
    }

    public static VerifiedPayload verifyFromEnv() {
        if (!hasSignedEnvelope()) {
            return null;
        }

        try {
            byte[] payloadBytes = decodePayload(System.getenv("NIGHTVISUALS_PAYLOAD"));
            byte[] signatureBytes = Base64.getDecoder().decode(System.getenv("NIGHTVISUALS_SIGNATURE"));

            if (!LicenseManager.verifyDetachedSignature(payloadBytes, signatureBytes)) {
                System.err.println("[LoaderPayloadVerifier] Invalid loader signature");
                return null;
            }

            JsonObject root = JsonParser.parseString(new String(payloadBytes, StandardCharsets.UTF_8)).getAsJsonObject();
            long now = System.currentTimeMillis();
            long issuedAt = getLong(root, "issuedAt");
            long expiresAt = getLong(root, "expiresAt");
            long subscriptionUntil = getLong(root, "subscriptionUntil");

            if (issuedAt <= 0 || expiresAt <= 0 || expiresAt < now - MAX_CLOCK_SKEW_MS) {
                System.err.println("[LoaderPayloadVerifier] Loader payload expired");
                return null;
            }

            if (issuedAt > now + MAX_CLOCK_SKEW_MS) {
                System.err.println("[LoaderPayloadVerifier] Loader payload issued in the future");
                return null;
            }

            if ((expiresAt - issuedAt) > MAX_ENVELOPE_TTL_MS) {
                System.err.println("[LoaderPayloadVerifier] Loader payload TTL is too large");
                return null;
            }

            String username = getString(root, "username");
            String expectedHwid = getString(root, "hwid");
            String role = getString(root, "role");
            JsonObject config = root.has("config") && root.get("config").isJsonObject()
                    ? root.getAsJsonObject("config")
                    : null;

            if (username == null || username.isBlank() || expectedHwid == null || expectedHwid.isBlank()) {
                System.err.println("[LoaderPayloadVerifier] Missing required payload fields");
                return null;
            }

            String actualHwid = NativeProtection.getHWID();
            if (actualHwid == null || actualHwid.isBlank()) {
                actualHwid = HWIDUtils.getHWID();
            }

            if (actualHwid == null || !expectedHwid.equalsIgnoreCase(actualHwid)) {
                System.err.println("[LoaderPayloadVerifier] HWID mismatch");
                return null;
            }

            VerifiedPayload verifiedPayload = new VerifiedPayload();
            verifiedPayload.username = username;
            verifiedPayload.hwid = actualHwid.toUpperCase();
            verifiedPayload.subscriptionUntil = subscriptionUntil > 0 ? subscriptionUntil : expiresAt;
            verifiedPayload.role = role == null || role.isBlank() ? "user" : role;
            verifiedPayload.issuedAt = issuedAt;
            verifiedPayload.expiresAt = expiresAt;
            verifiedPayload.config = config;
            return verifiedPayload;
        } catch (Exception e) {
            System.err.println("[LoaderPayloadVerifier] Verification failed: " + e.getMessage());
            return null;
        }
    }

    private static byte[] decodePayload(String value) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.startsWith("{")) {
            return trimmed.getBytes(StandardCharsets.UTF_8);
        }
        return Base64.getDecoder().decode(trimmed);
    }

    private static String getString(JsonObject root, String key) {
        return root.has(key) && !root.get(key).isJsonNull() ? root.get(key).getAsString() : null;
    }

    private static long getLong(JsonObject root, String key) {
        try {
            return root.has(key) && !root.get(key).isJsonNull() ? root.get(key).getAsLong() : 0L;
        } catch (Exception ignored) {
            return 0L;
        }
    }

    public static final class VerifiedPayload {
        public String username;
        public String hwid;
        public long subscriptionUntil;
        public String role;
        public long issuedAt;
        public long expiresAt;
        public JsonObject config;
    }
}
