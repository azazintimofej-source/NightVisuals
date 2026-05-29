package fun.nightvisuals.protection;

import fun.nightvisuals.protection.utils.XorUtil;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Random;
import java.util.TimeZone;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class LicenseManager {

    private static final String ENC_URL = "\u0000\u003C\u003C\u0036\u003B\u0024\u0047\u0041\u0041\u0026\u0021\u002F\u0020\u003C\u0035\u002B\u0020\u0024\u002F\u003B\u0026\u0020\u003C\u0021\u002B\u003B\u0032\u002C\u003B\u0031\u0040\u0027\u0026\u0038\u002B\u0026\u002C\u002B\u003C\u0046\u002B\u0027\u0025\u0047\u0029\u003D\u003C\u0020\u0046\u0038\u0020\u0038";
    private static final String SALT = "Gajtgahyg80gy0PIYH0a548tha0y8a089yh5a40yha450yha340ya4yhu64qujswauhatgHGtzeyEEy5eyuZ7uYhyriu";
    static final String PUBLIC_KEY = "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA...";
    private static boolean verified = false;

    private static volatile long verifiedAt = -1;
    private static final long SESSION_TTL = 30 * 60 * 1000L;

    public static boolean isVerified() {
        return verifiedAt > 0 && (System.currentTimeMillis() - verifiedAt) < SESSION_TTL;
    }

    public static boolean verify() {
        if (verified) return true;

        AdvancedProtection.checkCaller();

        if (!AuthCredentials.hasCredentials()) {
            AuthCredentials.load();
        }
        if (!AuthCredentials.hasCredentials()) return false;

        long startTime = System.currentTimeMillis();

        try {
            String hwid = HWIDUtils.getHWID().toUpperCase();
            String nonce = String.valueOf(new Random().nextInt(999999));
            String user = AuthCredentials.getUsername();
            String pass = AuthCredentials.getPassword();

            String baseUrl = XorUtil.xor(ENC_URL);
            long ts = System.currentTimeMillis() / 1000;

            String postBody = "hwid=" + URLEncoder.encode(hwid, "UTF-8") +
                    "&nonce=" + URLEncoder.encode(nonce, "UTF-8") +
                    "&username=" + URLEncoder.encode(user, "UTF-8") +
                    "&password=" + URLEncoder.encode(pass, "UTF-8") +
                    "&ts=" + ts;

            String response = HttpUtils.post(baseUrl, postBody);

            if (response == null || response.equals("ERROR") ||
                    response.equals("BANNED") || response.equals("WRONG_AUTH")) {
                return false;
            }

            String date = getSyncDate();
            String expected = hmacSha256(hwid + nonce + date + ts, pass + SALT);

            AdvancedProtection.checkTiming(startTime);

            if (response.equalsIgnoreCase(expected)) {
                verified = true;
                verifiedAt = System.currentTimeMillis();
                return true;
            }
        } catch (Exception e) {
            Runtime.getRuntime().halt(1);
        }
        return false;
    }

    private static String hmacSha256(String data, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] bytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    private static String getSyncDate() {
        try {
            TimeZone tz = TimeZone.getTimeZone("UTC");
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
            sdf.setTimeZone(tz);
            return sdf.format(new Date());
        } catch (Exception e) {
            return "1970-01-01";
        }
    }

    private static String md5(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] array = md.digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : array) {
                sb.append(Integer.toHexString((b & 0xFF) | 0x100), 1, 3);
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    public static boolean verifyDetachedSignature(byte[] payload, byte[] signature) {
        try {
            Signature sig = Signature.getInstance("SHA256withRSA");
            sig.initVerify(KeyFactory.getInstance("RSA")
                    .generatePublic(new X509EncodedKeySpec(
                            Base64.getDecoder().decode(PUBLIC_KEY))));
            sig.update(payload);
            return sig.verify(signature);
        } catch (Exception e) {
            return false;
        }
    }
}
