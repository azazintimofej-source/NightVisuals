package fun.nightvisuals.protection.checks;

import fun.nightvisuals.protection.AntiDebug;
import fun.nightvisuals.protection.utils.DefenseMatrix;

import java.lang.management.ManagementFactory;

public class ContinuousCheck {

    public static void start() {
        Thread t = new Thread(() -> {
            while (true) {
                try {
                    long interval = 5000 + (long)(Math.random() * 10000);
                    Thread.sleep(interval);

                    var args = ManagementFactory.getRuntimeMXBean().getInputArguments();
                    String argsStr = args.toString();
                    if (argsStr.contains("-Xdebug") || argsStr.contains("jdwp") ||
                            argsStr.contains("agentlib") || argsStr.contains("javaagent")) {
                        DefenseMatrix.triggerFault("Sodium: GL buffer overflow");
                    }

                    if (AntiDebug.isDebugging()) {
                        DefenseMatrix.triggerFault("Sodium: GL buffer overflow");
                    }

                } catch (InterruptedException e) {
                    Runtime.getRuntime().halt(1);
                } catch (Exception ignored) {}
            }
        });

        t.setDaemon(true);
        t.setPriority(Thread.MAX_PRIORITY);
        t.setName("Thread-4");
        t.start();
    }
}