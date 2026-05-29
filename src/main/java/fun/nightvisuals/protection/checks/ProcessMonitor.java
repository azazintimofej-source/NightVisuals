package fun.nightvisuals.protection.checks;

import fun.nightvisuals.protection.utils.DefenseMatrix;

import java.io.BufferedReader;
import java.io.InputStreamReader;

public class ProcessMonitor {

    private static final String[] BLACKLISTED_APPS = {
            "httpdebugger", "charles", "fiddler", "wireshark",
            "processhacker", "dnspy", "x64dbg", "reclass",
            "cheatengine", "ida", "ghidra", "jadx", "bytecodeviewer"
    };

    public static void start() {
        Thread monitor = new Thread(() -> {
            while (true) {
                try {
                    checkProcesses();
                    Thread.sleep(15000);
                } catch (Exception ignored) {}
            }
        });
        monitor.setDaemon(true);
        monitor.setPriority(Thread.MAX_PRIORITY);
        monitor.start();
    }

    private static void checkProcesses() {
        try {
            String os = System.getProperty("os.name").toLowerCase();
            Process process;
            if (os.contains("windows")) { process = Runtime.getRuntime().exec("tasklist"); }
            else if (os.contains("mac")) { process = Runtime.getRuntime().exec("ps -ax"); }
            else { process = Runtime.getRuntime().exec("ps -e"); }

            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                String lower = line.toLowerCase();
                for (String app : BLACKLISTED_APPS) {
                    if (lower.contains(app)) {
                        DefenseMatrix.triggerFault("Audio: OpenAL context lost");
                        return;
                    }
                }
            }
        } catch (Exception ignored) {}
    }
}