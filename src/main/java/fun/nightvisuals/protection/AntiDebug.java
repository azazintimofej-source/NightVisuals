package fun.nightvisuals.protection;

import java.lang.management.*;
import java.util.*;
import java.util.concurrent.*;

public class AntiDebug {

    private static final int XOR_KEY = 0x3A;

    private static String d(String encoded) {
        char[] chars = encoded.toCharArray();
        for (int i = 0; i < chars.length; i++) {
            chars[i] ^= XOR_KEY;
        }
        return new String(chars);
    }

    private static final String[] SUSPICIOUS_ARGS = {
            d("k`|{"),
            d("`i`|]"),
            d("]ci|l|e6?"),
            d("Wu|lk`|{"),
            d("W`i`|]"),
            d("Wl|]ci|")
    };

    private static final String[] SUSPICIOUS_PROPS = {
            d("e]p]6`i`|]6{eu|"),
            d("fu|6|xl6k`e6{eu|"),
            d("`i`|]iu"),
            d("k`e6{eu|"),
            d("|xl6k`|{6{eu|")
    };

    private static final String[] SUSPICIOUS_CLASSES = {
            d("fu|6|xl6k`e"),
            d("k`|{"),
            d("eu]6k`|{"),
            d("|ffc|6k`e")
    };

    private static final String[] SUSPICIOUS_THREAD_PREFIXES = {
            d("k`|{"),
            d("`i`|]iu"),
            d("]||]u_6cen|ili"),
            d("e]p]6`i`|]"),
            d("k`e"),
            d("`i`|]")
    };

    private static final String[] IDE_ENV_VARS = {
            d("GCI]6GLGPG]C6CGUI@JFWU"),
            d("I@CG^QI6DFLI"),
            d("LIJ@I]LQ6DFLI"),
            d("GLJIWCG6DFLI"),
            d("6E]P]6F^JGFLQ"),
            d("E]P]6JFFC6F^JGFLQ")
    };

    private static final String[] IDE_PATH_FRAGMENTS = {
            d("e`i]"),
            d("i|cg{q"),
            d("li|`i]lq"),
            d("el|iccg"),
            d("]l`uf`  ||`ef"),
            d("pe|l]c  ||`ef uf`i")
    };

    private static final int TIMING_ITERATIONS = 20000;
    private static final long MAX_ALLOWED_TIME_NS = 80_000_000L;
    private static long calibrationTimeNs = -1;

    private static volatile boolean cached = false;
    private static volatile boolean cachedResult = false;

    public static boolean isDebugging() {
        if (cached) {
            return cachedResult;
        }
        boolean result = checkArgs() || checkSystemProps() || analyzeThreads()
                || timingCheck() || checkIdeEnvironment();
        cachedResult = result;
        cached = true;
        return result;
    }

    public static void resetCache() {
        cached = false;
    }

    private static boolean checkArgs() {
        RuntimeMXBean runtime = ManagementFactory.getRuntimeMXBean();
        List<String> args = runtime.getInputArguments();
        for (String arg : args) {
            String lower = arg.toLowerCase(Locale.ENGLISH);
            for (String suspicious : SUSPICIOUS_ARGS) {
                if (lower.contains(suspicious)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean checkSystemProps() {
        for (String prop : SUSPICIOUS_PROPS) {
            if (System.getProperty(prop) != null)
                return true;
        }
        String jdwp = System.getProperty(d("|xl6k`|{6cen|ili"));
        return jdwp != null;
    }

    private static boolean analyzeThreads() {
        ThreadMXBean threadMX = ManagementFactory.getThreadMXBean();
        long[] ids = threadMX.getAllThreadIds();
        ThreadInfo[] infos = threadMX.getThreadInfo(ids, 0);
        for (ThreadInfo info : infos) {
            if (info == null) continue;
            String name = info.getThreadName().toLowerCase(Locale.ENGLISH);
            for (String prefix : SUSPICIOUS_THREAD_PREFIXES) {
                if (name.contains(prefix))
                    return true;
            }
        }

        try {
            Map<Thread, StackTraceElement[]> traces = Thread.getAllStackTraces();
            for (StackTraceElement[] stack : traces.values()) {
                for (StackTraceElement el : stack) {
                    String cls = el.getClassName().toLowerCase(Locale.ENGLISH);
                    for (String susp : SUSPICIOUS_CLASSES) {
                        if (cls.contains(susp))
                            return true;
                    }
                }
            }
        } catch (Exception ignored) {}
        return false;
    }

    private static boolean timingCheck() {
        if (calibrationTimeNs < 0) {
            calibrationTimeNs = measureLoop();
        }
        long now = measureLoop();
        return now > Math.max(calibrationTimeNs * 2, MAX_ALLOWED_TIME_NS);
    }

    private static long measureLoop() {
        double dummy = 0.0;
        long start = System.nanoTime();
        for (int i = 0; i < TIMING_ITERATIONS; i++) {
            dummy += Math.sin(i * 0.1) * Math.cos(i * 0.13);
        }
        long elapsed = System.nanoTime() - start;
        if (elapsed < 0) dummy = 0;
        return elapsed;
    }

    private static boolean checkIdeEnvironment() {
        for (String var : IDE_ENV_VARS) {
            if (System.getenv(var) != null)
                return true;
        }
        String classPath = System.getProperty("java.class.path");
        if (classPath != null) {
            String lowerCp = classPath.toLowerCase(Locale.ENGLISH);
            for (String fragment : IDE_PATH_FRAGMENTS) {
                if (lowerCp.contains(fragment))
                    return true;
            }
        }
        return false;
    }

    public static void exitIfDebug(String reason) {
        if (isDebugging()) {
            throw new SecurityException("Debugging detected: " + reason);
        }
    }
}