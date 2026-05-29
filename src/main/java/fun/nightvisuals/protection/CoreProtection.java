package fun.nightvisuals.protection;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

public class CoreProtection {

    static {
        try {
            loadNativeFromJar();
        } catch (UnsatisfiedLinkError e) {
            System.err.println("[CoreProtection] Failed to load native library!");
            e.printStackTrace();
        } catch (Exception e) {
            System.err.println("[CoreProtection] Failed to extract native library!");
            e.printStackTrace();
        }
    }

    private static void loadNativeFromJar() {
        String libName = "nightvisuals.dll";
        String resourcePath = "/native/" + libName;

        try {
            System.loadLibrary("nightvisuals");
            System.out.println("[CoreProtection] Native library loaded from system path ✅");
            return;
        } catch (UnsatisfiedLinkError ignored) {
        }

        File tempDir = new File(System.getProperty("java.io.tmpdir"), "nightvisuals");
        if (!tempDir.exists()) {
            tempDir.mkdirs();
        }
        File cachedLib = new File(tempDir, libName);

        if (cachedLib.exists()) {
            try {
                System.load(cachedLib.getAbsolutePath());
                System.out.println("[CoreProtection] Native library loaded from cache: " + cachedLib.getAbsolutePath() + " ✅");
                return;
            } catch (UnsatisfiedLinkError e) {
                cachedLib.delete();
            }
        }

        try (InputStream is = CoreProtection.class.getResourceAsStream(resourcePath)) {
            if (is == null) {
                System.err.println("[CoreProtection] Native library not found in JAR at: " + resourcePath);
                throw new UnsatisfiedLinkError("Resource not found: " + resourcePath);
            }

            String uniqueName = "nv_" + System.nanoTime() + ".dll";
            File tempLib = new File(tempDir, uniqueName);

            Files.copy(is, tempLib.toPath(), StandardCopyOption.REPLACE_EXISTING);

            System.load(tempLib.getAbsolutePath());

            tempLib.deleteOnExit();

            System.out.println("[CoreProtection] Native library loaded from JAR: " + tempLib.getAbsolutePath() + " ✅");
        } catch (Exception e) {
            throw new UnsatisfiedLinkError("Failed to extract native library: " + e.getMessage());
        }
    }

    public static native boolean isVirtualMachine();

    public static native boolean checkHooks();

    public static native boolean verifyCodeIntegrity();

    public static native long getTimingChecksum();

    public static native boolean isSuspiciousParent();

    public static boolean runAllChecks() {
        System.out.println("[CoreProtection] Running all checks...");

        if (isVirtualMachine()) {
            System.err.println("[CoreProtection] ❌ VM detected!");
            return false;
        }
        System.out.println("[CoreProtection] ✅ VM check passed");

        if (checkHooks()) {
            System.err.println("[CoreProtection] ❌ Hooks detected!");
            return false;
        }
        System.out.println("[CoreProtection] ✅ Hook check passed");

        if (verifyCodeIntegrity()) {
            System.err.println("[CoreProtection] ❌ Integrity check failed!");
            return false;
        }
        System.out.println("[CoreProtection] ✅ Integrity check passed");

        if (isSuspiciousParent()) {
            System.err.println("[CoreProtection] ❌ Suspicious parent process!");
            return false;
        }
        System.out.println("[CoreProtection] ✅ Parent process check passed");

        long timing = getTimingChecksum();
        if (timing < 0 || timing > 500) {
            System.err.println("[CoreProtection] ❌ Timing anomaly: " + timing + "ms");
            return false;
        }
        System.out.println("[CoreProtection] ✅ Timing check passed (" + timing + "ms)");

        System.out.println("[CoreProtection] ✅ All checks passed!");
        return true;
    }
}