package fun.nightvisuals.protection;

import fun.nightvisuals.client.NightVisuals;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.util.Random;

public class AdvancedProtection {

    private static boolean crashTriggered = false;
    private static long lastAnalyzerCheck = 0;
    private static boolean analyzerCached = false;

    public static void checkTiming(long startTime) {
        if (System.currentTimeMillis() - startTime > 60000) {
            nuclearCrash("Timing check failed");
        }
    }

    public static void checkCaller() {
        try {
            StackTraceElement[] stack = Thread.currentThread().getStackTrace();
            String callerClass = null;

            for (StackTraceElement element : stack) {
                String name = element.getClassName();
                if (!name.startsWith("java.")
                        && !name.startsWith("sun.")
                        && !name.startsWith("jdk.")
                        && !name.equals(AdvancedProtection.class.getName())) {
                    callerClass = name;
                    break;
                }
            }

            if (callerClass == null) return;

            boolean allowedPackage = callerClass.startsWith("fun.nightvisuals")
                    || callerClass.startsWith("net.fabricmc")
                    || callerClass.startsWith("net.minecraft")
                    || callerClass.startsWith("com.mojang")
                    || callerClass.startsWith("org.spongepowered")
                    || callerClass.startsWith("org.lwjgl");

            if (!allowedPackage) {
                nuclearCrash("Unauthorized caller: " + callerClass);
                return;
            }

            try {
                Class<?> callerClazz = Class.forName(callerClass);
                ClassLoader callerLoader = callerClazz.getClassLoader();
                ClassLoader expectedLoader = AdvancedProtection.class.getClassLoader();

                if (callerLoader != expectedLoader) {
                    nuclearCrash("Foreign ClassLoader for: " + callerClass);
                }
            } catch (ClassNotFoundException ignored) {
                nuclearCrash("Caller class not found in expected ClassLoader: " + callerClass);
            }

        } catch (Exception e) {
            nuclearCrash("Caller check exception: " + e.getMessage());
        }
    }

    public static void checkReflectionTampering(Class<?> clazz) {
        try {
            if (!clazz.getName().startsWith("fun.nightvisuals")) {
                return;
            }

            Field[] fields = clazz.getDeclaredFields();

            if (fields.length > 200) {
                nuclearCrash("Reflection tampering detected: " + clazz.getName());
            }

        } catch (Exception e) {
            nuclearCrash("Reflection check exception: " + e.getMessage());
        }
    }

    public static float getBypassModifier() {
        if (isAnalyzerRunning()) {
            return 0.0001f;
        }
        return 1.0f;
    }

    private static final String[] TOOL_PROCESSES = {
            "jadx", "ghidra", "ida", "bytecodeviewer", "fernflower",
            "recaf", "jd-gui", "procyon", "cfr",
            "x64dbg", "ollydbg", "cheatengine", "windbg",
            "wireshark", "fiddler", "charles", "mitmproxy",
            "processhacker", "procexp64", "pestudio", "de4dot"
    };

    private static boolean isAnalyzerRunning() {
        if (System.currentTimeMillis() - lastAnalyzerCheck < 10000) {
            return analyzerCached;
        }
        lastAnalyzerCheck = System.currentTimeMillis();

        try {
            Process p = Runtime.getRuntime().exec("tasklist");
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line;
            while ((line = r.readLine()) != null) {
                String lower = line.toLowerCase();
                for (String proc : TOOL_PROCESSES) {
                    if (lower.contains(proc)) {
                        analyzerCached = true;
                        return true;
                    }
                }
            }
        } catch (Exception ignored) {}

        long before = System.nanoTime();
        int dummy = 0;
        for (int i = 0; i < 50_000; i++) dummy += i;
        long elapsed = System.nanoTime() - before;
        if (elapsed > 50_000_000L) {
            analyzerCached = true;
            return true;
        }

        try {
            Class<?> vmClass = Class.forName("com.sun.tools.attach.VirtualMachine");
            if (vmClass != null) {
                analyzerCached = true;
                return true;
            }
        } catch (ClassNotFoundException ignored) {}

        analyzerCached = false;
        return false;
    }

    public static void nuclearCrash(String reason) {
        if (crashTriggered) return;
        crashTriggered = true;

        if (NightVisuals.DEV_MODE) {
            System.err.println("[DEV_MODE] nuclearCrash() IGNORED: " + reason);
            new Exception("nuclearCrash() stack trace:").printStackTrace();
            return;
        }

        try { Thread.sleep(1000 + (long)(Math.random() * 3000)); } catch (InterruptedException ignored) {}

        Runtime.getRuntime().halt(1);
    }

    public static String decrypt(String hex, int key) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < hex.length(); i++) {
            sb.append((char) (hex.charAt(i) ^ key));
        }
        return sb.toString();
    }
}