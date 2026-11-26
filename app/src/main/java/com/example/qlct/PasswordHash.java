package com.example.qlct;

import android.os.Build;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.Mac;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

final class PasswordHash {
    private static final String ALGORITHM = "pbkdf2-sha256";
    private static final int ITERATIONS = 600_000;
    private static final int KEY_BYTES = 32;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHash() { }

    static String encode(String password) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        return ALGORITHM + "$" + ITERATIONS + "$" + Base64.encodeToString(salt, Base64.NO_WRAP)
                + "$" + Base64.encodeToString(derive(password, salt, ITERATIONS), Base64.NO_WRAP);
    }

    static boolean verify(String password, String stored) {
        if (stored == null) {
            return false;
        }
        String[] parts = stored.split("\\$", -1);
        if (parts.length != 4 || !ALGORITHM.equals(parts[0])) {
            return false;
        }
        try {
            int rounds = Integer.parseInt(parts[1]);
            byte[] salt = Base64.decode(parts[2], Base64.NO_WRAP);
            byte[] expected = Base64.decode(parts[3], Base64.NO_WRAP);
            return rounds >= ITERATIONS && rounds <= 2_000_000 && salt.length == 16
                    && expected.length == KEY_BYTES && MessageDigest.isEqual(expected, derive(password, salt, rounds));
        } catch (IllegalArgumentException invalidHash) {
            return false;
        }
    }

    private static byte[] derive(String password, byte[] salt, int rounds) {
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                PBEKeySpec key = new PBEKeySpec(password.toCharArray(), salt, rounds, KEY_BYTES * Byte.SIZE);
                try {
                    return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(key).getEncoded();
                } finally {
                    key.clearPassword();
                }
            }
            return deriveWithMac(password, salt, rounds);
        } catch (GeneralSecurityException error) {
            throw new IllegalStateException("PBKDF2 unavailable", error);
        }
    }

    // RFC 8018 PBKDF2 block 1 supplies all 32 bytes of a SHA-256 key.
    static byte[] deriveWithMac(String password, byte[] salt, int rounds) throws GeneralSecurityException {
        byte[] key = password.getBytes(StandardCharsets.UTF_8);
        try {
            byte[] block = Arrays.copyOf(salt, salt.length + 4);
            block[block.length - 1] = 1;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key.length == 0 ? new byte[1] : key, "HmacSHA256"));
            byte[] digest = mac.doFinal(block);
            byte[] result = digest.clone();
            for (int round = 1; round < rounds; round++) {
                mac.update(digest);
                mac.doFinal(digest, 0);
                for (int index = 0; index < result.length; index++) {
                    result[index] ^= digest[index];
                }
            }
            Arrays.fill(digest, (byte) 0);
            return result;
        } finally {
            Arrays.fill(key, (byte) 0);
        }
    }
}
