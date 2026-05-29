package fun.nightvisuals.protection;

import java.io.*;
import java.nio.file.*;

public class NativeProtection {

    static boolean loaded = false;
    static String loadError = null;

    public static void load() {
        if (loaded) return;

        try {
            String tempDir = System.getProperty("java.io.tmpdir");
            File dllFile = new File(tempDir, "nightvisuals_" + System.currentTimeMillis() + ".dll");

            InputStream in = NativeProtection.class.getResourceAsStream("/native/nightvisuals.dll");
            if (in == null) {
                loadError = "DLL resource not found in JAR (/native/nightvisuals.dll)";
                System.err.println("[NativeProtection] " + loadError);
                listNativeResources();
                return;
            }

            byte[] dllData = in.readAllBytes();
            if (dllData.length < 1000) {
                loadError = "DLL too small (" + dllData.length + " bytes), possibly corrupted";
                System.err.println("[NativeProtection] " + loadError);
                return;
            }

            try (FileOutputStream fos = new FileOutputStream(dllFile)) {
                fos.write(dllData);
            }

            if (!dllFile.exists() || dllFile.length() == 0) {
                loadError = "Failed to write DLL to temp";
                System.err.println("[NativeProtection] " + loadError);
                return;
            }

            try {
                System.load(dllFile.getAbsolutePath());
                loaded = true;
                dllFile.deleteOnExit();
                System.out.println("[NativeProtection] Loaded ✅ (size: " + dllData.length + " bytes)");
            } catch (UnsatisfiedLinkError e) {
                loadError = "UnsatisfiedLinkError: " + e.getMessage();
                System.err.println("[NativeProtection] Load error: " + loadError);
                System.err.println("[NativeProtection] DLL path: " + dllFile.getAbsolutePath());
                System.err.println("[NativeProtection] Java arch: " + System.getProperty("os.arch"));
            }

        } catch (Throwable t) {
            loadError = t.getClass().getSimpleName() + ": " + t.getMessage();
            System.err.println("[NativeProtection] Load failed: " + loadError);
        }
    }

    private static void listNativeResources() {
        try {
            var resources = NativeProtection.class.getClassLoader().getResources("/native/");
            System.out.println("[NativeProtection] Looking for native resources...");

            boolean found = false;
            while (resources.hasMoreElements()) {
                var url = resources.nextElement();
                System.out.println("[NativeProtection]   Found: " + url);
                found = true;
            }

            if (!found) {
                System.out.println("[NativeProtection]   No /native/ directory found!");
                System.out.println("[NativeProtection]   Checking root for .dll files...");

                var allRes = NativeProtection.class.getClassLoader().getResources("");
                while (allRes.hasMoreElements()) {
                    var url = allRes.nextElement();
                    if (url.toString().endsWith(".dll")) {
                        System.out.println("[NativeProtection]   Found DLL: " + url);
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[NativeProtection] Error listing resources: " + e.getMessage());
        }
    }


    public static String getStatus() {
        if (loaded) return "LOADED";
        if (loadError != null) return "ERROR: " + loadError;
        return "NOT_LOADED";
    }

    public static native boolean isDebuggerAttached();
    public static native String getRealHWID();
    public static native boolean checkMemoryDump();
    public static native byte[] nativeEncrypt(byte[] data, String key);
    public static native byte[] nativeDecrypt(byte[] data, String key);

    public static boolean verifyDebugger() {
        if (!loaded) return false;
        try {
            return isDebuggerAttached();
        } catch (Throwable t) {
            System.err.println("[NativeProtection] verifyDebugger error: " + t.getMessage());
            return false;
        }
    }

    public static String getHWID() {
        if (!loaded) return HWIDUtils.getHWID();

        try {
            String hwid = getRealHWID();
            return (hwid == null || hwid.isEmpty()) ? HWIDUtils.getHWID() : hwid;
        } catch (Throwable t) {
            return HWIDUtils.getHWID();
        }
    }

    public static boolean detectDump() {
        if (!loaded) return false;

        try {
            return checkMemoryDump();
        } catch (Throwable t) {
            return false;
        }
    }

    public static byte[] encrypt(byte[] data, String key) {
        if (!loaded) return data;

        try {
            byte[] result = nativeEncrypt(data, key);
            return result != null ? result : data;
        } catch (Throwable t) {
            return data;
        }
    }

    public static byte[] decrypt(byte[] data, String key) {
        return encrypt(data, key);
    }
}