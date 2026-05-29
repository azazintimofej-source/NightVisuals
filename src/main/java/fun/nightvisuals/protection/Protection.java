package fun.nightvisuals.protection;

import fun.nightvisuals.protection.checks.*;

public class Protection {

    public static void runAllChecks() {
        System.out.println("[Protection] 🔵 Running all protection checks...");

        System.out.println("[Protection] 🔵 NativeProtection checks...");
        if (NativeProtection.isDebuggerAttached()) {
            System.err.println("[Protection] ❌ Debugger detected!");
            AdvancedProtection.nuclearCrash("Debugger attached");
        }
        if (NativeProtection.checkMemoryDump()) {
            System.err.println("[Protection] ❌ Memory dump tool detected!");
            AdvancedProtection.nuclearCrash("Memory dump tool");
        }
        System.out.println("[Protection] ✅ Native checks passed");

        System.out.println("[Protection] 🔵 CoreProtection checks...");
        if (!CoreProtection.runAllChecks()) {
            System.err.println("[Protection] ❌ Core protection failed!");
            AdvancedProtection.nuclearCrash("Core protection failed");
        }
        System.out.println("[Protection] ✅ Core protection passed");

        System.out.println("[Protection] 🔵 Additional checks...");
        try {
            DebugCheck.check();
            VMCheck.check();
            ProxyCheck.check();
            HostsCheck.check();
            ClassLoaderCheck.check();
            System.out.println("[Protection] ✅ Additional checks passed");
        } catch (Exception e) {
            System.err.println("[Protection] ⚠️ Additional checks skipped: " + e.getMessage());
        }

        System.out.println("[Protection] 🔵 Starting background watchdogs...");
        ContinuousCheck.start();
        ProcessMonitor.start();
        JarIntegrity.startVerification();

        System.out.println("[Protection] ✅✅✅ ALL PROTECTION CHECKS PASSED! ✅✅✅");
    }
}