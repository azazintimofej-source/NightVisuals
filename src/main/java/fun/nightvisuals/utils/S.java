package fun.nightvisuals.utils;

import java.util.HashMap;
import java.util.Map;

public class S {
    private static final String[] POOL = new String[1024];
    private static final int[] KEYS = new int[1024];
    private static boolean initialized = false;

    private static final Map<String, String> DECRYPT_CACHE = new HashMap<>();

    static {
        initPool();
        initialized = true;
    }

    private static void initPool() {
        // S.set(index, encrypted, key)
    }

    public static void set(int index, String encrypted, int key) {
        if (index >= 0 && index < POOL.length) {
            POOL[index] = encrypted;
            KEYS[index] = key;
        }
    }

    public static String get(int index) {
        if (index < 0 || index >= POOL.length) {
            return "";
        }
        String s = POOL[index];
        if (s == null) return "";

        String cached = DECRYPT_CACHE.get(s);
        if (cached != null) {
            return cached;
        }

        char[] chars = s.toCharArray();
        int key = KEYS[index];
        for (int i = 0; i < chars.length; i++) {
            chars[i] = (char)(chars[i] ^ key);
        }
        String result = new String(chars);
        DECRYPT_CACHE.put(s, result);
        return result;
    }

    public static String enc(String encrypted, int key) {
        if (encrypted == null || key == 0) return "";

        String cached = DECRYPT_CACHE.get(encrypted);
        if (cached != null) {
            return cached;
        }

        char[] chars = encrypted.toCharArray();
        for (int i = 0; i < chars.length; i++) {
            chars[i] = (char)(chars[i] ^ key);
        }
        String result = new String(chars);

        DECRYPT_CACHE.put(encrypted, result);

        return result;
    }
}