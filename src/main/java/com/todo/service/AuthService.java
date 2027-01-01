package com.todo.service;

import com.todo.model.User;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Map;

public class AuthService {
    private static final int MIN_PASSWORD_LENGTH = 8;

    private final Map<Long, User> users;
    private final SecureRandom secureRandom = new SecureRandom();
    private long nextUserId = 1;
    private Long currentUserId = null;

    public AuthService(Map<Long, User> users) {
        this.users = users;
    }

    public User register(String username, String password) {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("نام کاربری الزامی است.");
        }
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("رمز عبور الزامی است.");
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("رمز عبور باید دست‌کم ۸ نویسه داشته باشد.");
        }

        String trimmedUsername = username.trim();
        for (User existing : users.values()) {
            if (existing.getUsername().equals(trimmedUsername)) {
                throw new IllegalArgumentException("این نام کاربری قبلاً ثبت شده است.");
            }
        }

        String hash = hashPassword(password);
        User user = new User(nextUserId++, trimmedUsername, hash);
        users.put(user.getId(), user);
        return user;
    }

    public User login(String username, String password) {
        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) {
            throw new IllegalArgumentException("نام کاربری یا رمز عبور نادرست است.");
        }
        String trimmedUsername = username.trim();
        for (User user : users.values()) {
            if (user.getUsername().equals(trimmedUsername)) {
                if (verifyPassword(password, user.getPasswordHash())) {
                    this.currentUserId = user.getId();
                    return user;
                }
                break;
            }
        }
        throw new IllegalArgumentException("نام کاربری یا رمز عبور نادرست است.");
    }

    public void logout() {
        if (currentUserId == null) {
            throw new IllegalStateException("شما وارد حساب کاربری نشده‌اید.");
        }
        this.currentUserId = null;
    }

    public boolean isLoggedIn() {
        return currentUserId != null;
    }

    public Long getCurrentUserId() {
        return currentUserId;
    }

    public User getCurrentUser() {
        if (currentUserId == null) {
            return null;
        }
        return users.get(currentUserId);
    }

    public long requireCurrentUserId() {
        if (currentUserId == null) {
            throw new IllegalStateException("برای انجام این عملیات باید ابتدا وارد حساب کاربری شوید.");
        }
        return currentUserId;
    }

    private String hashPassword(String rawPassword) {
        byte[] salt = new byte[16];
        secureRandom.nextBytes(salt);
        String saltHex = HexFormat.of().formatHex(salt);
        String digestHex = sha256Hex(saltHex + ":" + rawPassword);
        return saltHex + ":" + digestHex;
    }

    private boolean verifyPassword(String rawPassword, String storedHash) {
        String[] parts = storedHash.split(":", 2);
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
            throw new RuntimeException("الگوریتم هش در دسترس نیست.", e);
        }
    }
}
