package com.example.qlct;

import org.junit.Test;

import java.nio.charset.StandardCharsets;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import static org.junit.Assert.assertArrayEquals;

public class PasswordHashTest {
    @Test
    public void api25FallbackMatchesStandardImplementationForUnicode() throws Exception {
        String password = "mật-khẩu-🔒";
        byte[] salt = "test-salt-for-pbkdf2".getBytes(StandardCharsets.UTF_8);
        int iterations = 1000;
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, 256);
        byte[] expected = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        assertArrayEquals(expected, PasswordHash.deriveWithMac(password, salt, iterations));
        spec.clearPassword();
    }
}
