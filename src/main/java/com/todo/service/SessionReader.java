package com.todo.service;

import java.util.Optional;

public interface SessionReader {
    boolean isAuthenticated();

    Optional<Long> getCurrentUserId();

    long requireCurrentUserId();
}
