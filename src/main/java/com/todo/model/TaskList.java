package com.todo.model;

import java.util.Objects;

public class TaskList {
    private final long id;
    private final long ownerId;
    private final String name;

    public TaskList(long id, long ownerId, String name) {
        if (name == null) {
            throw new IllegalArgumentException("نام فهرست الزامی است.");
        }
        String trimmed = name.trim();
        if (trimmed.isEmpty() || trimmed.length() > 40) {
            throw new IllegalArgumentException("نام فهرست باید بین ۱ تا ۴۰ نویسه باشد.");
        }
        this.id = id;
        this.ownerId = ownerId;
        this.name = trimmed;
    }

    public long getId() {
        return id;
    }

    public long getOwnerId() {
        return ownerId;
    }

    public String getName() {
        return name;
    }

    public boolean isOwnedBy(long userId) {
        return this.ownerId == userId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TaskList other)) return false;
        return id == other.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
