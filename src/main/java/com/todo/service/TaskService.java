package com.todo.service;

import com.todo.model.Priority;
import com.todo.model.Task;
import com.todo.model.TaskList;
import com.todo.model.TaskStatus;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TaskService {
    private static final DateTimeFormatter STRICT_DATE =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    public record OverdueTaskItem(Task task, String listName) {}

    public enum DueDateAction {
        KEEP,
        CLEAR,
        SET
    }

    private final Map<Long, TaskList> lists;
    private final Map<Long, Task> tasks;
    private final AuthService authService;
    private final Clock clock;
    private long nextTaskId = 1;

    public TaskService(Map<Long, TaskList> lists, Map<Long, Task> tasks, AuthService authService) {
        this(lists, tasks, authService, Clock.systemDefaultZone());
    }

    public TaskService(Map<Long, TaskList> lists, Map<Long, Task> tasks, AuthService authService, Clock clock) {
        this.lists = lists;
        this.tasks = tasks;
        this.authService = authService;
        this.clock = clock;
    }

    public Task addTask(long listId, String title, Priority priority, String dueDateText) {
        long userId = authService.requireCurrentUserId();
        requireOwnedList(listId, userId);

        String validTitle = Task.validateTitle(title);
        if (priority == null) {
            throw new IllegalArgumentException("اولویت الزامی است.");
        }
        LocalDate dueDate = parseAndValidateFutureDate(dueDateText);

        Task task = new Task(nextTaskId++, listId, validTitle, priority, dueDate);
        tasks.put(task.getId(), task);
        return task;
    }

    public List<Task> getTasksOfList(long listId) {
        long userId = authService.requireCurrentUserId();
        requireOwnedList(listId, userId);

        List<Task> result = new ArrayList<>();
        for (Task task : tasks.values()) {
            if (task.getListId() == listId) {
                result.add(task);
            }
        }
        return result;
    }

    public Task getOwnedTask(long taskId) {
        long userId = authService.requireCurrentUserId();
        return requireOwnedTask(taskId, userId);
    }

    public Task editTask(long taskId, String newTitle, Priority newPriority, DueDateAction dueDateAction, String newDueDateText) {
        long userId = authService.requireCurrentUserId();
        Task task = requireOwnedTask(taskId, userId);

        if (!task.isPending()) {
            throw new IllegalStateException("فقط کارهای انجام‌نشده قابل ویرایش هستند.");
        }

        // validate all incoming values before mutating anything
        String resolvedTitle = (newTitle == null) ? task.getTitle() : Task.validateTitle(newTitle);
        Priority resolvedPriority = (newPriority == null) ? task.getPriority() : newPriority;
        LocalDate resolvedDueDate = switch (dueDateAction) {
            case KEEP -> task.getDueDate();
            case CLEAR -> null;
            case SET -> {
                if (newDueDateText == null || newDueDateText.trim().isEmpty()) {
                    throw new IllegalArgumentException("تاریخ مهلت نامعتبر است. قالب درست: YYYY-MM-DD");
                }
                yield parseAndValidateFutureDate(newDueDateText);
            }
        };

        task.updateFields(resolvedTitle, resolvedPriority, resolvedDueDate);
        return task;
    }

    public Task changeTaskStatus(long taskId, TaskStatus newStatus) {
        long userId = authService.requireCurrentUserId();
        Task task = requireOwnedTask(taskId, userId);
        task.changeStatus(newStatus);
        return task;
    }

    public void deleteTask(long taskId) {
        long userId = authService.requireCurrentUserId();
        requireOwnedTask(taskId, userId);
        tasks.remove(taskId);
    }

    public List<OverdueTaskItem> getOverdueTasks() {
        long userId = authService.requireCurrentUserId();
        LocalDate today = LocalDate.now(clock);

        Map<Long, String> ownedListNames = new HashMap<>();
        for (TaskList list : lists.values()) {
            if (list.isOwnedBy(userId)) {
                ownedListNames.put(list.getId(), list.getName());
            }
        }

        List<OverdueTaskItem> overdue = new ArrayList<>();
        for (Task task : tasks.values()) {
            String listName = ownedListNames.get(task.getListId());
            if (listName != null && task.isOverdue(today)) {
                overdue.add(new OverdueTaskItem(task, listName));
            }
        }

        overdue.sort(Comparator
                .comparing((OverdueTaskItem item) -> item.task().getDueDate())
                .thenComparingLong(item -> item.task().getId()));
        return overdue;
    }

    private TaskList requireOwnedList(long listId, long userId) {
        TaskList list = lists.get(listId);
        if (list == null || !list.isOwnedBy(userId)) {
            throw new IllegalArgumentException("مورد یافت نشد");
        }
        return list;
    }

    private Task requireOwnedTask(long taskId, long userId) {
        Task task = tasks.get(taskId);
        if (task == null) {
            throw new IllegalArgumentException("مورد یافت نشد");
        }
        TaskList list = lists.get(task.getListId());
        if (list == null || !list.isOwnedBy(userId)) {
            throw new IllegalArgumentException("مورد یافت نشد");
        }
        return task;
    }

    private LocalDate parseAndValidateFutureDate(String rawDate) {
        if (rawDate == null || rawDate.trim().isEmpty()) {
            return null;
        }
        LocalDate parsed;
        try {
            parsed = LocalDate.parse(rawDate.trim(), STRICT_DATE);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("تاریخ مهلت نامعتبر است. یک تاریخ معتبر میلادی با قالب YYYY-MM-DD وارد کنید.");
        }
        LocalDate today = LocalDate.now(clock);
        if (parsed.isBefore(today)) {
            throw new IllegalArgumentException("مهلت باید از امروز (" + today + ") به بعد باشد.");
        }
        return parsed;
    }
}
