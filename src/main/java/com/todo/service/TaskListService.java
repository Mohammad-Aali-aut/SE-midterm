package com.todo.service;

import com.todo.exception.BusinessRuleException;
import com.todo.exception.NotFoundException;
import com.todo.model.ListName;
import com.todo.model.TaskList;
import com.todo.model.TaskStatus;
import com.todo.repository.TaskListRepository;
import com.todo.repository.TaskRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class TaskListService {
    public record TaskListSummary(long id, ListName name, int incompleteCount) {}

    private final TaskListRepository taskListRepository;
    private final TaskRepository taskRepository;
    private final SessionReader sessionReader;

    public TaskListService(TaskListRepository taskListRepository,
                           TaskRepository taskRepository,
                           SessionReader sessionReader) {
        this.taskListRepository = Objects.requireNonNull(taskListRepository, "taskListRepository");
        this.taskRepository = Objects.requireNonNull(taskRepository, "taskRepository");
        this.sessionReader = Objects.requireNonNull(sessionReader, "sessionReader");
    }

    public TaskList createList(String rawName) {
        long userId = sessionReader.requireCurrentUserId();
        ListName name = new ListName(rawName);
        if (taskListRepository.existsByOwnerIdAndName(userId, name)) {
            throw new BusinessRuleException("فهرستی با این نام قبلاً ایجاد شده است.");
        }

        TaskList list = new TaskList(taskListRepository.nextId(), userId, name);
        return taskListRepository.save(list);
    }

    public List<TaskListSummary> getUserLists() {
        long userId = sessionReader.requireCurrentUserId();
        List<TaskList> ownedLists = taskListRepository.findByOwnerId(userId);
        List<TaskListSummary> summaries = new ArrayList<>(ownedLists.size());
        for (TaskList list : ownedLists) {
            int incomplete = taskRepository.countByListIdAndStatus(list.getId(), TaskStatus.PENDING);
            summaries.add(new TaskListSummary(list.getId(), list.getName(), incomplete));
        }
        return summaries;
    }

    public void deleteList(long listId) {
        long userId = sessionReader.requireCurrentUserId();
        TaskList list = taskListRepository.findById(listId)
                .filter(l -> l.isOwnedBy(userId))
                .orElseThrow(NotFoundException::new);

        if (taskRepository.countByListId(list.getId()) > 0) {
            throw new BusinessRuleException("فهرست خالی نیست و قابل حذف نمی‌باشد (حتی وجود کار انجام‌شده مانع حذف است).");
        }

        taskListRepository.deleteById(list.getId());
    }
}
