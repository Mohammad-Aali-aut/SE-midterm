package com.todo.service;

import com.todo.exception.AuthenticationException;

import java.util.Optional;

public class InMemorySessionManager implements SessionReader, SessionWriter {
    private Long currentUserId = null;

    @Override
    public boolean isAuthenticated() {
        return currentUserId != null;
    }

    @Override
    public Optional<Long> getCurrentUserId() {
        return Optional.ofNullable(currentUserId);
    }

    @Override
    public long requireCurrentUserId() {
        if (currentUserId == null) {
            throw new AuthenticationException("برای انجام این عملیات باید ابتدا وارد حساب کاربری شوید.");
        }
        return currentUserId;
    }

    @Override
    public void login(long userId) {
        this.currentUserId = userId;
    }

    @Override
    public void logout() {
        if (currentUserId == null) {
            throw new AuthenticationException("شما وارد حساب کاربری نشده‌اید.");
        }
        this.currentUserId = null;
    }
}
