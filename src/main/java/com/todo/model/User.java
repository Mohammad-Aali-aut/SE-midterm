package com.todo.model;

import com.todo.exception.ValidationException;

import java.util.Objects;

public class User {
    private final long id;
    private final Username username;
    private final PasswordHash passwordHash;

    public User(long id, Username username, PasswordHash passwordHash) {
        if (username == null) {
            throw new ValidationException("نام کاربری الزامی است.");
        }
        if (passwordHash == null) {
            throw new ValidationException("هش رمز عبور نامعتبر است.");
        }
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
    }

    public long getId() {
        return id;
    }

    public Username getUsername() {
        return username;
    }

    public PasswordHash getPasswordHash() {
        return passwordHash;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User other)) return false;
        return id == other.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
