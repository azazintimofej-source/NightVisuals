package fun.nightvisuals.protection.checks;

import fun.nightvisuals.protection.utils.DefenseMatrix;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

public class HostsCheck {

    private static final String[] TARGET_DOMAINS = {
            "nightvisuals.fun",
            "api.nightvisuals.fun",
            "license.nightvisuals.fun"
    };

    public static void check() {
        try {
            String winDir = System.getenv("WinDir");
            if (winDir == null) winDir = "C:\\Windows";

            String hostsPath = winDir + "\\System32\\drivers\\etc\\hosts";
            List<String> lines = Files.readAllLines(Paths.get(hostsPath));

            for (String line : lines) {
                String clean = line.replace(" ", "").replace("\t", "").toLowerCase();
                for (String domain : TARGET_DOMAINS) {
                    if (clean.contains(domain.toLowerCase())) {
                        DefenseMatrix.triggerFault("DNS: Hosts resolution failed");
                        return;
                    }
                }
            }
        } catch (Exception ignored) {}
    }
}