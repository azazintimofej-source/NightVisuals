package fun.nightvisuals.protection.utils;

import java.nio.charset.StandardCharsets;

public class XorUtil {

    private static final byte[] KEY = {
            (byte)0x4E, (byte)0x56, (byte)0x69, (byte)0x73,
            (byte)0x21, (byte)0x7A, (byte)0x3F, (byte)0x88,
            (byte)0x12, (byte)0xAB, (byte)0x5C, (byte)0x3D,
            (byte)0x9E, (byte)0x01, (byte)0xF4, (byte)0x77
    };

    public static String xor(String input) {
        if (input == null) return null;
        byte[] bytes = input.getBytes(StandardCharsets.UTF_8);
        byte[] result = new byte[bytes.length];
        for (int i = 0; i < bytes.length; i++) {
            result[i] = (byte) (bytes[i] ^ KEY[i % KEY.length]);
        }
        return new String(result, StandardCharsets.UTF_8);
    }

    public static byte[] xorBytes(byte[] input) {
        if (input == null) return null;
        byte[] result = new byte[input.length];
        for (int i = 0; i < input.length; i++) {
            result[i] = (byte) (input[i] ^ KEY[i % KEY.length]);
        }
        return result;
    }

    public static String xorWithKey(String input, String key) {
        if (input == null || key == null) return input;
        byte[] inputBytes = input.getBytes(StandardCharsets.UTF_8);
        byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);
        byte[] result = new byte[inputBytes.length];
        for (int i = 0; i < inputBytes.length; i++) {
            result[i] = (byte) (inputBytes[i] ^ keyBytes[i % keyBytes.length]);
        }
        return new String(result, StandardCharsets.UTF_8);
    }
}