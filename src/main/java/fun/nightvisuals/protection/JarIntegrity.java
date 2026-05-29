package fun.nightvisuals.protection;

import fun.nightvisuals.protection.utils.DefenseMatrix;

import java.io.*;
import java.net.URLDecoder;
import java.security.*;
import java.util.*;
import java.util.jar.*;

public class JarIntegrity {

    public static native String getRealHash();

    public static void startVerification() {
        if (fun.nightvisuals.client.NightVisuals.DEV_MODE) {
            System.out.println("[Integrity] ⚠️ DEV_MODE - Integrity check skipped");
            return;
        }

        if (getRealHash().equals("PLACEHOLDER_HASH_INJECTED_BY_GRADLE")) {
            DefenseMatrix.triggerFault("ResourceCache: Failed to load chunk data");
            return;
        }

        Thread checker = new Thread(() -> {
            try {
                Thread.sleep(5000);

                while (!Thread.currentThread().isInterrupted()) {
                    String realHash = calculateHash();

                    if (realHash.isEmpty() || !realHash.equals(getRealHash())) {
                        for (int i = 0; i < 5; i++)
                            DefenseMatrix.triggerFault("ResourceCache: Failed to load chunk data");
                        return;
                    }

                    Thread.sleep(60000 + (long)(Math.random() * 120000));
                }
            } catch (InterruptedException e) {
                DefenseMatrix.triggerFault("ResourceCache: Failed to load chunk data");
            } catch (Exception e) {
                for (int i = 0; i < 5; i++)
                    DefenseMatrix.triggerFault("ResourceCache: Failed to load chunk data");
            }
        });

        checker.setDaemon(true);
        checker.setPriority(Thread.MIN_PRIORITY);
        checker.setName("Render-Worker-2");
        checker.start();
    }

    static String calculateHash() {
        try {
            String jarPath = JarIntegrity.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI().getPath();
            jarPath = URLDecoder.decode(jarPath, "UTF-8");

            MessageDigest md = MessageDigest.getInstance("SHA-256");
            String selfName = JarIntegrity.class.getName().replace('.', '/') + ".class";

            try (JarFile jf = new JarFile(new File(jarPath))) {
                List<JarEntry> entries = new ArrayList<>();
                Enumeration<JarEntry> e = jf.entries();
                while (e.hasMoreElements()) entries.add(e.nextElement());
                entries.sort(Comparator.comparing(JarEntry::getName));

                for (JarEntry entry : entries) {
                    if (entry.isDirectory()) continue;
                    if (entry.getName().startsWith("META-INF/")) continue;
                    if (entry.getName().equals(selfName)) continue;

                    md.update(entry.getName().getBytes("UTF-8"));
                    try (InputStream is = jf.getInputStream(entry)) {
                        byte[] buffer = new byte[8192];
                        int read;
                        while ((read = is.read(buffer)) != -1) {
                            md.update(buffer, 0, read);
                        }
                    }
                }
            }

            byte[] hash = md.digest();
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            for (int i = 0; i < 5; i++)
                DefenseMatrix.triggerFault("ResourceCache: Failed to load chunk data");
            return "";
        }
    }
}