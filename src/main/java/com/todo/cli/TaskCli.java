package com.todo.cli;

import com.todo.exception.ValidationException;
import com.todo.model.Priority;
import com.todo.model.Task;
import com.todo.model.TaskStatus;
import com.todo.service.TaskService;
import com.todo.service.TaskService.DueDateAction;
import com.todo.service.TaskService.OverdueTaskItem;

import java.util.List;
import java.util.Objects;

public class TaskCli {
    private final TaskService taskService;
    private final InputReader input;
    private final OutputWriter output;

    public TaskCli(TaskService taskService, InputReader input, OutputWriter output) {
        this.taskService = Objects.requireNonNull(taskService, "taskService");
        this.input = Objects.requireNonNull(input, "input");
        this.output = Objects.requireNonNull(output, "output");
    }

    public void handleAddTask() {
        long listId = readId("شناسهٔ فهرست: ");
        String title = input.readLine("عنوان کار (۱ تا ۸۰ نویسه): ");
        String priorityInput = input.readLine("اولویت (1: کم، 2: متوسط، 3: زیاد): ");
        String dueDateInput = input.readLine("مهلت میلادی YYYY-MM-DD (اختیاری، برای بدون مهلت Enter بزنید): ");

        Priority priority = Priority.fromInput(priorityInput);
        Task task = taskService.addTask(listId, title, priority, dueDateInput);
        output.println("کار با موفقیت اضافه شد. شناسه: " + task.getId());
    }

    public void handleViewTasksOfList() {
        long listId = readId("شناسهٔ فهرست: ");
        List<Task> tasks = taskService.getTasksOfList(listId);
        if (tasks.isEmpty()) {
            output.println("این فهرست خالی است.");
            return;
        }
        for (Task task : tasks) {
            String dueText = task.getDueDate().map(Object::toString).orElse("بدون مهلت");
            output.println("شناسه: " + task.getId()
                    + " | عنوان: " + task.getTitle()
                    + " | اولویت: " + task.getPriority().getPersianLabel()
                    + " | مهلت: " + dueText
                    + " | وضعیت: " + task.getStatus().getPersianLabel());
        }
    }

    public void handleEditTask() {
        long taskId = readId("شناسهٔ کار برای ویرایش: ");
        Task existing = taskService.getOwnedTask(taskId);
        if (!existing.isPending()) {
            output.println("خطا: فقط کارهای انجام‌نشده قابل ویرایش هستند.");
            return;
        }

        String titleInput = input.readLine("عنوان جدید (برای بدون تغییر Enter بزنید): ");
        String priorityInput = input.readLine("اولویت جدید [1: کم، 2: متوسط، 3: زیاد] (برای بدون تغییر Enter بزنید): ");
        String dueDateInput = input.readLine("مهلت جدید YYYY-MM-DD (Enter برای بدون تغییر، - برای حذف مهلت): ");

        String newTitle = (titleInput == null || titleInput.isEmpty()) ? null : titleInput;
        Priority newPriority = (priorityInput == null || priorityInput.isEmpty())
                ? null : Priority.fromInput(priorityInput);

        DueDateAction action;
        String dueText = null;
        if (dueDateInput == null || dueDateInput.isEmpty()) {
            action = DueDateAction.KEEP;
        } else if (dueDateInput.trim().equals("-")) {
            action = DueDateAction.CLEAR;
        } else {
            action = DueDateAction.SET;
            dueText = dueDateInput;
        }

        taskService.editTask(taskId, newTitle, newPriority, action, dueText);
        output.println("کار با موفقیت ویرایش شد.");
    }

    public void handleChangeTaskStatus() {
        long taskId = readId("شناسهٔ کار: ");
        String statusInput = input.readLine("وضعیت جدید (1: انجام‌شده، 2: انجام‌نشده): ");
        TaskStatus targetStatus = parseStatusInput(statusInput);
        Task updated = taskService.changeTaskStatus(taskId, targetStatus);
        output.println("وضعیت کار به «" + updated.getStatus().getPersianLabel() + "» تغییر کرد.");
    }

    public void handleDeleteTask() {
        long taskId = readId("شناسهٔ کار برای حذف: ");
        Task task = taskService.getOwnedTask(taskId);
        String confirm = input.readLine("آیا از حذف کار «" + task.getTitle() + "» مطمئن هستید؟ (y/n): ");
        if (isConfirmed(confirm)) {
            taskService.deleteTask(taskId);
            output.println("کار با موفقیت حذف شد.");
        } else {
            output.println("حذف کار لغو شد.");
        }
    }

    public void handleViewOverdueTasks() {
        List<OverdueTaskItem> overdueItems = taskService.getOverdueTasks();
        if (overdueItems.isEmpty()) {
            output.println("کار عقب‌افتاده‌ای وجود ندارد.");
            return;
        }
        output.println("کارهای عقب‌افتاده:");
        for (OverdueTaskItem item : overdueItems) {
            Task t = item.task();
            output.println("شناسه: " + t.getId()
                    + " | فهرست: " + item.listName()
                    + " | عنوان: " + t.getTitle()
                    + " | اولویت: " + t.getPriority().getPersianLabel()
                    + " | مهلت: " + t.getDueDate().orElseThrow());
        }
    }

    private TaskStatus parseStatusInput(String raw) {
        if (raw == null) {
            throw new ValidationException("وضعیت واردشده نامعتبر است.");
        }
        return switch (raw.trim().toLowerCase()) {
            case "1", "done", "انجام‌شده", "انجام شده" -> TaskStatus.DONE;
            case "2", "pending", "انجام‌نشده", "انجام نشده" -> TaskStatus.PENDING;
            default -> throw new ValidationException("وضعیت واردشده نامعتبر است. عدد 1 یا 2 را وارد کنید.");
        };
    }

    private boolean isConfirmed(String raw) {
        if (raw == null) {
            return false;
        }
        String normalized = raw.trim().toLowerCase();
        return normalized.equals("y") || normalized.equals("yes")
                || normalized.equals("بله") || normalized.equals("آره");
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
