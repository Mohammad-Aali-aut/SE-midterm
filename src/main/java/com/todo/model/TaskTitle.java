package com.todo.model;

import com.todo.exception.ValidationException;

import java.util.Objects;

public final class TaskTitle {
    private static final int MAX_LENGTH = 80;
    private final String value;

    public TaskTitle(String raw) {
        if (raw == null) {
            throw new ValidationException("عنوان کار الزامی است.");
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty() || trimmed.length() > MAX_LENGTH) {
            throw new ValidationException("عنوان کار باید بین ۱ تا ۸۰ نویسه باشد.");
        }
        this.value = trimmed;
    }

    public String getValue() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TaskTitle other)) return false;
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
