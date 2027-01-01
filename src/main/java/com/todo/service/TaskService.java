package com.todo.service;

import com.todo.exception.BusinessRuleException;
import com.todo.exception.NotFoundException;
import com.todo.exception.ValidationException;
import com.todo.model.DueDate;
import com.todo.model.ListName;
import com.todo.model.Priority;
import com.todo.model.Task;
import com.todo.model.TaskList;
import com.todo.model.TaskStatus;
import com.todo.model.TaskTitle;
import com.todo.repository.TaskListRepository;
import com.todo.repository.TaskRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class TaskService {
    public record OverdueTaskItem(Task task, ListName listName) {}

    public enum DueDateAction {
        KEEP,
        CLEAR,
        SET
    }

    private final TaskListRepository taskListRepository;
    private final TaskRepository taskRepository;
    private final SessionReader sessionReader;
    private final DateProvider dateProvider;

    public TaskService(TaskListRepository taskListRepository,
                       TaskRepository taskRepository,
                       SessionReader sessionReader,
                       DateProvider dateProvider) {
        this.taskListRepository = Objects.requireNonNull(taskListRepository, "taskListRepository");
        this.taskRepository = Objects.requireNonNull(taskRepository, "taskRepository");
        this.sessionReader = Objects.requireNonNull(sessionReader, "sessionReader");
        this.dateProvider = Objects.requireNonNull(dateProvider, "dateProvider");
    }

    public Task addTask(long listId, String rawTitle, Priority priority, String rawDueDate) {
        long userId = sessionReader.requireCurrentUserId();
        requireOwnedList(listId, userId);

        TaskTitle title = new TaskTitle(rawTitle);
        if (priority == null) {
            throw new ValidationException("اولویت الزامی است.");
        }
        DueDate dueDate = parseOptionalFutureDueDate(rawDueDate);

        Task task = new Task(taskRepository.nextId(), listId, title, priority, dueDate);
        return taskRepository.save(task);
    }

    public List<Task> getTasksOfList(long listId) {
        long userId = sessionReader.requireCurrentUserId();
        requireOwnedList(listId, userId);
        return taskRepository.findByListId(listId);
    }

    public Task getOwnedTask(long taskId) {
        long userId = sessionReader.requireCurrentUserId();
        return requireOwnedTask(taskId, userId);
    }

    public Task editTask(long taskId,
                         String rawTitle,
                         Priority newPriority,
                         DueDateAction dueDateAction,
                         String rawDueDate) {
        long userId = sessionReader.requireCurrentUserId();
        Task task = requireOwnedTask(taskId, userId);

        if (!task.isPending()) {
            throw new BusinessRuleException("فقط کارهای انجام‌نشده قابل ویرایش هستند.");
        }

        LocalDate today = dateProvider.today();
        TaskTitle resolvedTitle = (rawTitle == null) ? task.getTitle() : new TaskTitle(rawTitle);
        Priority resolvedPriority = (newPriority == null) ? task.getPriority() : newPriority;
        DueDate resolvedDueDate = switch (dueDateAction) {
            case KEEP -> task.getDueDate().orElse(null);
            case CLEAR -> null;
            case SET -> {
                DueDate parsed = DueDate.parseStrict(rawDueDate);
                yield DueDate.ofFutureOrToday(parsed.getDate(), today);
            }
        };

        task.edit(resolvedTitle, resolvedPriority, resolvedDueDate, today);
        return taskRepository.save(task);
    }

    public Task changeTaskStatus(long taskId, TaskStatus newStatus) {
        long userId = sessionReader.requireCurrentUserId();
        Task task = requireOwnedTask(taskId, userId);
        task.changeStatus(newStatus);
        return taskRepository.save(task);
    }

    public void deleteTask(long taskId) {
        long userId = sessionReader.requireCurrentUserId();
        Task task = requireOwnedTask(taskId, userId);
        taskRepository.deleteById(task.getId());
    }

    public List<OverdueTaskItem> getOverdueTasks() {
        long userId = sessionReader.requireCurrentUserId();
        LocalDate today = dateProvider.today();

        List<TaskList> ownedLists = taskListRepository.findByOwnerId(userId);
        if (ownedLists.isEmpty()) {
            return List.of();
        }

        Map<Long, ListName> listNamesById = new HashMap<>();
        for (TaskList list : ownedLists) {
            listNamesById.put(list.getId(), list.getName());
        }

        List<Task> allOwnedTasks = taskRepository.findByListIds(listNamesById.keySet());
        List<OverdueTaskItem> overdue = new ArrayList<>();
        for (Task task : allOwnedTasks) {
            if (task.isOverdue(today)) {
                overdue.add(new OverdueTaskItem(task, listNamesById.get(task.getListId())));
            }
        }

        overdue.sort(Comparator
                .comparing((OverdueTaskItem item) -> item.task().getDueDate().orElseThrow())
                .thenComparingLong(item -> item.task().getId()));
        return overdue;
    }

    private TaskList requireOwnedList(long listId, long userId) {
        return taskListRepository.findById(listId)
                .filter(list -> list.isOwnedBy(userId))
                .orElseThrow(NotFoundException::new);
    }

    private Task requireOwnedTask(long taskId, long userId) {
        Task task = taskRepository.findById(taskId).orElseThrow(NotFoundException::new);
        requireOwnedList(task.getListId(), userId);
        return task;
    }

    private DueDate parseOptionalFutureDueDate(String rawDate) {
        if (rawDate == null || rawDate.trim().isEmpty()) {
            return null;
        }
        DueDate parsed = DueDate.parseStrict(rawDate);
        return DueDate.ofFutureOrToday(parsed.getDate(), dateProvider.today());
    }
}
