package com.todo.model;

import com.todo.exception.ValidationException;

import java.util.Objects;

public final class PasswordHash {
    private final String value;

    public PasswordHash(String hash) {
        if (hash == null || hash.isBlank()) {
            throw new ValidationException("هش رمز عبور نامعتبر است.");
        }
        this.value = hash;
    }

    public String getValue() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PasswordHash other)) return false;
        return value.equals(other.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }
}
