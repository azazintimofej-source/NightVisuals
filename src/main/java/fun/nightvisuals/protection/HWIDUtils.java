package fun.nightvisuals.protection;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class HWIDUtils {

    public static String getHWID() {
        if (NativeProtection.loaded) {
            return NativeProtection.getRealHWID();
        }

        try {
            String mainInfo = System.getenv("PROCESSOR_IDENTIFIER")
                    + System.getenv("COMPUTERNAME")
                    + System.getProperty("user.name")
                    + getDiskSerial();

            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(mainInfo.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();

            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString().toUpperCase().substring(0, 16);
        } catch (Exception e) {
            return "UNKNOWN_ID_FALLBACK";
        }
    }

    private static String getDiskSerial() {
        try {
            Process process = Runtime.getRuntime().exec("wmic diskdrive get serialnumber");
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            StringBuilder sb = new StringBuilder();
            while ((line = reader.readLine()) != null) {
                sb.append(line.trim());
            }
            return sb.toString().replace("SerialNumber", "").trim();
        } catch (Exception e) {
            return "NO_DISK_ID";
        }
    }
}