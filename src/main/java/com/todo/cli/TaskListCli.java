package com.todo.cli;

import com.todo.exception.ValidationException;
import com.todo.model.TaskList;
import com.todo.service.TaskListService;
import com.todo.service.TaskListService.TaskListSummary;

import java.util.List;
import java.util.Objects;

public class TaskListCli {
    private final TaskListService taskListService;
    private final InputReader input;
    private final OutputWriter output;

    public TaskListCli(TaskListService taskListService, InputReader input, OutputWriter output) {
        this.taskListService = Objects.requireNonNull(taskListService, "taskListService");
        this.input = Objects.requireNonNull(input, "input");
        this.output = Objects.requireNonNull(output, "output");
    }

    public void handleCreateList() {
        String name = input.readLine("نام فهرست (۱ تا ۴۰ نویسه): ");
        TaskList list = taskListService.createList(name);
        output.println("فهرست با موفقیت ایجاد شد. شناسه: " + list.getId() + " | نام: " + list.getName());
    }

    public void handleViewLists() {
        List<TaskListSummary> summaries = taskListService.getUserLists();
        if (summaries.isEmpty()) {
            output.println("هنوز فهرستی ندارید.");
            return;
        }
        output.println("فهرست‌های شما:");
        for (TaskListSummary summary : summaries) {
            output.println("شناسه: " + summary.id()
                    + " | نام: " + summary.name()
                    + " | کارهای انجام‌نشده: " + summary.incompleteCount());
        }
    }

    public void handleDeleteList() {
        long listId = readId("شناسهٔ فهرست برای حذف: ");
        taskListService.deleteList(listId);
        output.println("فهرست با موفقیت حذف شد.");
    }

    private long readId(String prompt) {
        String raw = input.readLine(prompt);
        if (raw == null || raw.trim().isEmpty()) {
            throw new ValidationException("شناسه باید یک عدد معتبر باشد.");
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException("شناسه باید یک عدد معتبر باشد.");
        }
    }
}
