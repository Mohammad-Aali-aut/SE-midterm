package com.todo.model;

import com.todo.exception.ValidationException;

import java.util.Objects;

public class TaskList {
    private final long id;
    private final long ownerId;
    private final ListName name;

    public TaskList(long id, long ownerId, ListName name) {
        if (name == null) {
            throw new ValidationException("نام فهرست الزامی است.");
        }
        this.id = id;
        this.ownerId = ownerId;
        this.name = name;
    }

    public long getId() {
        return id;
    }

    public long getOwnerId() {
        return ownerId;
    }

    public ListName getName() {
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
