package com.todo.repository.memory;

import com.todo.exception.DataAccessException;
import com.todo.model.ListName;
import com.todo.model.TaskList;
import com.todo.repository.TaskListRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryTaskListRepository implements TaskListRepository {
    private final Map<Long, TaskList> storage = new LinkedHashMap<>();
    private long sequence = 1;

    @Override
    public long nextId() {
        return sequence++;
    }

    @Override
    public TaskList save(TaskList list) {
        if (list == null) {
            throw new DataAccessException("فهرست برای ذخیره‌سازی نمی‌تواند تهی باشد.");
        }
        storage.put(list.getId(), list);
        return list;
    }

    @Override
    public Optional<TaskList> findById(long id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<TaskList> findByOwnerId(long ownerId) {
        List<TaskList> result = new ArrayList<>();
        for (TaskList list : storage.values()) {
            if (list.isOwnedBy(ownerId)) {
                result.add(list);
            }
        }
        return Collections.unmodifiableList(result);
    }

    @Override
    public boolean existsByOwnerIdAndName(long ownerId, ListName name) {
        if (name == null) {
            throw new DataAccessException("نام فهرست برای جست‌وجو نمی‌تواند تهی باشد.");
        }
        for (TaskList list : storage.values()) {
            if (list.isOwnedBy(ownerId) && list.getName().equals(name)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean deleteById(long id) {
        return storage.remove(id) != null;
    }
}
