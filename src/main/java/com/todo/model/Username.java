package com.todo.model;

import com.todo.exception.ValidationException;

import java.util.Objects;

public final class Username {
    private final String value;

    public Username(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new ValidationException("نام کاربری الزامی است.");
        }
        this.value = raw.trim();
    }

    public String getValue() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Username other)) return false;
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
