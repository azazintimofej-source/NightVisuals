package fun.nightvisuals.protection.utils;

import java.util.Random;

public class DefenseMatrix {

    private static volatile int poisonLevel = 0;
    private static volatile long firstTriggerTime = 0;
    private static final Random chaos = new Random();

    public static synchronized void triggerFault(String reason) {
        poisonLevel++;

        if (firstTriggerTime == 0) {
            firstTriggerTime = System.currentTimeMillis();
            System.err.println("[Render] Warning: Skipped frame, backlog > 100ms");
        }

        if (poisonLevel >= (3 + (int)(System.nanoTime() & 3))) {
            prepareSilentNuclearExit();
        }
    }

    public static int corruptHudX(int x) {
        if (isPoisonActive(60000)) {
            return x + (chaos.nextInt(5) - 2);
        }
        return x;
    }

    public static int corruptHudY(int y) {
        if (isPoisonActive(60000)) {
            return y + (chaos.nextInt(3) - 1);
        }
        return y;
    }

    public static float corruptGamma(float originalGamma) {
        if (isPoisonActive(120000)) {
            return originalGamma + (chaos.nextFloat() - 0.5f) * 0.4f;
        }
        return originalGamma;
    }

    public static float corruptZoomFov(float targetFov) {
        if (isPoisonActive(90000)) {
            return targetFov + (chaos.nextFloat() - 0.5f) * 15.0f;
        }
        return targetFov;
    }

    public static double corruptRenderY(double originalY) {
        if (isPoisonActive(180000)) {
            if (chaos.nextInt(100) < poisonLevel * 5) {
                return originalY + (chaos.nextDouble() * poisonLevel * 0.5);
            }
        }
        return originalY;
    }

    public static void injectMicroStutter() {
        if (isPoisonActive(150000)) {
            if (chaos.nextInt(200) < poisonLevel) {
                try {
                    Thread.sleep(0, 500000);
                } catch (Exception ignored) {}
            }
        }
    }

    public static int corruptOverlayColor(int originalColor) {
        if (isPoisonActive(120000)) {
            if (chaos.nextInt(100) < 10) {
                return 0x00000000;
            }
        }
        return originalColor;
    }

    private static void prepareSilentNuclearExit() {
        Thread killer = new Thread(() -> {
            try {
                Thread.sleep(300000 + chaos.nextInt(600000));

                java.util.List<byte[]> memoryHog = new java.util.ArrayList<>();
                try {
                    while (true) memoryHog.add(new byte[1024 * 1024]);
                } catch (Throwable ignored) {}

            } catch (Throwable ignored) {}

            Runtime.getRuntime().halt(-1);
        });
        killer.setDaemon(true);
        killer.setPriority(Thread.MIN_PRIORITY);
        killer.setName("Sodium-Shader-Compiler");
        killer.start();
    }

    private static boolean isPoisonActive(long delayMs) {
        return poisonLevel > 0 && (System.currentTimeMillis() - firstTriggerTime) > delayMs;
    }

    public static boolean isFaulted() {
        return poisonLevel > 0;
    }
}