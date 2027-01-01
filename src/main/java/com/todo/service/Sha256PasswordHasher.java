package com.todo.service;

import com.todo.model.PasswordHash;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

public class Sha256PasswordHasher implements PasswordHasher {
    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    public PasswordHash hash(String rawPassword) {
        byte[] salt = new byte[16];
        secureRandom.nextBytes(salt);
        String saltHex = HexFormat.of().formatHex(salt);
        String digestHex = sha256Hex(saltHex + ":" + rawPassword);
        return new PasswordHash(saltHex + ":" + digestHex);
    }

    @Override
    public boolean matches(String rawPassword, PasswordHash expectedHash) {
        if (rawPassword == null || expectedHash == null) {
            return false;
        }
        String[] parts = expectedHash.getValue().split(":", 2);
        if (parts.length != 2) {
            return false;
        }
        String computed = sha256Hex(parts[0] + ":" + rawPassword);
        return MessageDigest.isEqual(
                computed.getBytes(StandardCharsets.UTF_8),
                parts[1].getBytes(StandardCharsets.UTF_8)
        );
    }

    private String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("الگوریتم هش در دسترس نیست.", e);
        }
    }
}
