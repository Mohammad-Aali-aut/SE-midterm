package com.todo.model;

import com.todo.exception.ValidationException;

import java.util.Objects;

public final class ListName {
    private static final int MAX_LENGTH = 40;
    private final String value;

    public ListName(String raw) {
        if (raw == null) {
            throw new ValidationException("نام فهرست الزامی است.");
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty() || trimmed.length() > MAX_LENGTH) {
            throw new ValidationException("نام فهرست باید بین ۱ تا ۴۰ نویسه باشد.");
        }
        this.value = trimmed;
    }

    public String getValue() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ListName other)) return false;
        return value.equals(other.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
