package com.todo.service;

import com.todo.exception.AuthenticationException;
import com.todo.exception.BusinessRuleException;
import com.todo.exception.ValidationException;
import com.todo.model.PasswordHash;
import com.todo.model.User;
import com.todo.model.Username;
import com.todo.repository.UserRepository;

import java.util.Objects;
import java.util.Optional;

public class AuthService {
    private static final int MIN_PASSWORD_LENGTH = 8;

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final SessionReader sessionReader;
    private final SessionWriter sessionWriter;

    public AuthService(UserRepository userRepository,
                       PasswordHasher passwordHasher,
                       SessionReader sessionReader,
                       SessionWriter sessionWriter) {
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository");
        this.passwordHasher = Objects.requireNonNull(passwordHasher, "passwordHasher");
        this.sessionReader = Objects.requireNonNull(sessionReader, "sessionReader");
        this.sessionWriter = Objects.requireNonNull(sessionWriter, "sessionWriter");
    }

    public User register(String rawUsername, String rawPassword) {
        Username username = new Username(rawUsername);
        if (rawPassword == null || rawPassword.isEmpty()) {
            throw new ValidationException("رمز عبور الزامی است.");
        }
        if (rawPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException("رمز عبور باید دست‌کم ۸ نویسه داشته باشد.");
        }
        if (userRepository.existsByUsername(username)) {
            throw new BusinessRuleException("این نام کاربری قبلاً ثبت شده است.");
        }

        PasswordHash hash = passwordHasher.hash(rawPassword);
        User user = new User(userRepository.nextId(), username, hash);
        return userRepository.save(user);
    }

    public User login(String rawUsername, String rawPassword) {
        if (rawUsername == null || rawUsername.trim().isEmpty() || rawPassword == null || rawPassword.isEmpty()) {
            throw new AuthenticationException("نام کاربری یا رمز عبور نادرست است.");
        }
        Username username = new Username(rawUsername);
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new AuthenticationException("نام کاربری یا رمز عبور نادرست است."));

        if (!passwordHasher.matches(rawPassword, user.getPasswordHash())) {
            throw new AuthenticationException("نام کاربری یا رمز عبور نادرست است.");
        }

        sessionWriter.login(user.getId());
        return user;
    }

    public void logout() {
        sessionWriter.logout();
    }

    public boolean isLoggedIn() {
        return sessionReader.isAuthenticated();
    }

    public Optional<User> getCurrentUser() {
        return sessionReader.getCurrentUserId().flatMap(userRepository::findById);
    }
}
