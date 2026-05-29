package fun.nightvisuals.protection.checks;

import fun.nightvisuals.protection.utils.DefenseMatrix;
import java.lang.management.ManagementFactory;

public class DebugCheck {
    private static final String[] DEBUG_FLAGS = { "-Xdebug", "-agentlib", "-Xrunjdwp", "jdwp", "debug" };

    public static void check() {
        var args = ManagementFactory.getRuntimeMXBean().getInputArguments();
        for (String arg : args) {
            for (String flag : DEBUG_FLAGS) {
                if (arg.toLowerCase().contains(flag)) {
                    DefenseMatrix.triggerFault("Fabric Renderer: Framebuffer mismatch");
                    return;
                }
            }
        }

        if (System.getProperty("java.compiler") != null) {
            DefenseMatrix.triggerFault("Fabric Renderer: Framebuffer mismatch");
            return;
        }

        long start = System.nanoTime();
        for (int i = 0; i < 5000; i++) { Math.sqrt(i * 2.5); }
        if (System.nanoTime() - start > 30_000_000) {
            DefenseMatrix.triggerFault("Fabric Renderer: Framebuffer mismatch");
        }
    }
}