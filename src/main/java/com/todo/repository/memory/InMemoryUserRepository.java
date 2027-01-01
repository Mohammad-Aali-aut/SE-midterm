package com.todo.repository.memory;

import com.todo.exception.DataAccessException;
import com.todo.model.User;
import com.todo.model.Username;
import com.todo.repository.UserRepository;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public class InMemoryUserRepository implements UserRepository {
    private final Map<Long, User> storage = new LinkedHashMap<>();
    private long sequence = 1;

    @Override
    public long nextId() {
        return sequence++;
    }

    @Override
    public User save(User user) {
        if (user == null) {
            throw new DataAccessException("کاربر برای ذخیره‌سازی نمی‌تواند تهی باشد.");
        }
        storage.put(user.getId(), user);
        return user;
    }

    @Override
    public Optional<User> findById(long id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public Optional<User> findByUsername(Username username) {
        if (username == null) {
            throw new DataAccessException("نام کاربری برای جست‌وجو نمی‌تواند تهی باشد.");
        }
        for (User user : storage.values()) {
            if (user.getUsername().equals(username)) {
                return Optional.of(user);
            }
        }
        return Optional.empty();
    }

    @Override
    public boolean existsByUsername(Username username) {
        return findByUsername(username).isPresent();
    }
}
