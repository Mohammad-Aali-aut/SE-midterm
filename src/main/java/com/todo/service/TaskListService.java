package com.todo.service;

import com.todo.model.Task;
import com.todo.model.TaskList;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class TaskListService {
    public record TaskListSummary(long id, String name, int incompleteCount) {}

    private final Map<Long, TaskList> lists;
    private final Map<Long, Task> tasks;
    private final AuthService authService;
    private long nextListId = 1;

    public TaskListService(Map<Long, TaskList> lists, Map<Long, Task> tasks, AuthService authService) {
        this.lists = lists;
        this.tasks = tasks;
        this.authService = authService;
    }

    public TaskList createList(String name) {
        long userId = authService.requireCurrentUserId();
        if (name == null) {
            throw new IllegalArgumentException("نام فهرست الزامی است.");
        }
        String trimmed = name.trim();
        if (trimmed.isEmpty() || trimmed.length() > 40) {
            throw new IllegalArgumentException("نام فهرست باید بین ۱ تا ۴۰ نویسه باشد.");
        }

        for (TaskList existing : lists.values()) {
            if (existing.isOwnedBy(userId) && existing.getName().equals(trimmed)) {
                throw new IllegalArgumentException("فهرستی با این نام قبلاً ایجاد شده است.");
            }
        }

        TaskList list = new TaskList(nextListId++, userId, trimmed);
        lists.put(list.getId(), list);
        return list;
    }

    public List<TaskListSummary> getUserLists() {
        long userId = authService.requireCurrentUserId();
        List<TaskListSummary> result = new ArrayList<>();
        for (TaskList list : lists.values()) {
            if (list.isOwnedBy(userId)) {
                int incomplete = 0;
                for (Task task : tasks.values()) {
                    if (task.getListId() == list.getId() && task.isPending()) {
                        incomplete++;
                    }
                }
                result.add(new TaskListSummary(list.getId(), list.getName(), incomplete));
            }
        }
        return result;
    }

    public void deleteList(long listId) {
        long userId = authService.requireCurrentUserId();
        TaskList list = lists.get(listId);
        if (list == null || !list.isOwnedBy(userId)) {
            throw new IllegalArgumentException("مورد یافت نشد");
        }

        for (Task task : tasks.values()) {
            if (task.getListId() == listId) {
                throw new IllegalStateException("فهرست خالی نیست و قابل حذف نمی‌باشد (حتی وجود کار انجام‌شده مانع حذف است).");
            }
        }

        lists.remove(listId);
    }
}
