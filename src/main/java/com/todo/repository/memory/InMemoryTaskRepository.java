package com.todo.repository.memory;

import com.todo.exception.DataAccessException;
import com.todo.model.Task;
import com.todo.model.TaskStatus;
import com.todo.repository.TaskRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class InMemoryTaskRepository implements TaskRepository {
    private final Map<Long, Task> storage = new LinkedHashMap<>();
    private long sequence = 1;

    @Override
    public long nextId() {
        return sequence++;
    }

    @Override
    public Task save(Task task) {
        if (task == null) {
            throw new DataAccessException("کار برای ذخیره‌سازی نمی‌تواند تهی باشد.");
        }
        storage.put(task.getId(), task);
        return task;
    }

    @Override
    public Optional<Task> findById(long id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<Task> findByListId(long listId) {
        List<Task> result = new ArrayList<>();
        for (Task task : storage.values()) {
            if (task.getListId() == listId) {
                result.add(task);
            }
        }
        return Collections.unmodifiableList(result);
    }

    @Override
    public List<Task> findByListIds(Set<Long> listIds) {
        if (listIds == null) {
            throw new DataAccessException("مجموعه شناسه‌های فهرست نمی‌تواند تهی باشد.");
        }
        if (listIds.isEmpty()) {
            return List.of();
        }
        List<Task> result = new ArrayList<>();
        for (Task task : storage.values()) {
            if (listIds.contains(task.getListId())) {
                result.add(task);
            }
        }
        return Collections.unmodifiableList(result);
    }

    @Override
    public int countByListId(long listId) {
        int count = 0;
        for (Task task : storage.values()) {
            if (task.getListId() == listId) {
                count++;
            }
        }
        return count;
    }

    @Override
    public int countByListIdAndStatus(long listId, TaskStatus status) {
        if (status == null) {
            throw new DataAccessException("وضعیت برای شمارش نمی‌تواند تهی باشد.");
        }
        int count = 0;
        for (Task task : storage.values()) {
            if (task.getListId() == listId && task.getStatus() == status) {
                count++;
            }
        }
        return count;
    }

    @Override
    public boolean deleteById(long id) {
        return storage.remove(id) != null;
    }
}
