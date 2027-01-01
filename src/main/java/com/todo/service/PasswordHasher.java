package com.todo.service;

import com.todo.model.PasswordHash;

public interface PasswordHasher {
    PasswordHash hash(String rawPassword);

    boolean matches(String rawPassword, PasswordHash expectedHash);
}
