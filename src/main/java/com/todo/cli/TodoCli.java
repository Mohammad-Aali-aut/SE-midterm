package com.todo.cli;

import com.todo.model.Priority;
import com.todo.model.Task;
import com.todo.model.TaskList;
import com.todo.model.TaskStatus;
import com.todo.model.User;
import com.todo.service.AuthService;
import com.todo.service.TaskListService;
import com.todo.service.TaskListService.TaskListSummary;
import com.todo.service.TaskService;
import com.todo.service.TaskService.DueDateAction;
import com.todo.service.TaskService.OverdueTaskItem;

import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Scanner;

public class TodoCli {
    private final AuthService authService;
    private final TaskListService taskListService;
    private final TaskService taskService;
    private final Scanner scanner;
    private final PrintStream out;

    public TodoCli(AuthService authService, TaskListService taskListService, TaskService taskService) {
        this(authService, taskListService, taskService, System.in, System.out);
    }

    public TodoCli(AuthService authService,
                   TaskListService taskListService,
                   TaskService taskService,
                   InputStream in,
                   PrintStream out) {
        this.authService = authService;
        this.taskListService = taskListService;
        this.taskService = taskService;
        this.scanner = new Scanner(in, StandardCharsets.UTF_8);
        this.out = out;
    }

    public void start() {
        out.println("=== سامانه مدیریت کارهای روزانه (To-Do List) ===");
        boolean running = true;
        while (running) {
            if (!authService.isLoggedIn()) {
                running = handleGuestMenu();
            } else {
                running = handleUserMenu();
            }
        }
        out.println("خدانگهدار.");
    }

    private boolean handleGuestMenu() {
        out.println();
        out.println("--- منوی مهمان ---");
        out.println("1. ثبت‌نام");
        out.println("2. ورود");
        out.println("0. خروج از برنامه");
        String choice = readLine("انتخاب شما: ");
        if (choice == null) {
            return false;
        }

        try {
            switch (choice.trim()) {
                case "1" -> handleRegister();
                case "2" -> handleLogin();
                case "0" -> {
                    return false;
                }
                default -> out.println("گزینه نامعتبر است.");
            }
        } catch (RuntimeException e) {
            out.println("خطا: " + e.getMessage());
        }
        return true;
    }

    private boolean handleUserMenu() {
        User current = authService.getCurrentUser();
        out.println();
        out.println("--- منوی کاربر (" + (current != null ? current.getUsername() : "") + ") ---");
        out.println("1. ایجاد فهرست");
        out.println("2. مشاهدهٔ فهرست‌ها");
        out.println("3. حذف فهرست");
        out.println("4. افزودن کار");
        out.println("5. مشاهدهٔ کارهای یک فهرست");
        out.println("6. ویرایش کار");
        out.println("7. تغییر وضعیت کار");
        out.println("8. حذف کار");
        out.println("9. مشاهدهٔ کارهای عقب‌افتاده");
        out.println("10. خروج از حساب کاربری");
        out.println("0. خروج از برنامه");

        String choice = readLine("انتخاب شما: ");
        if (choice == null) {
            return false;
        }

        try {
            switch (choice.trim()) {
                case "1" -> handleCreateList();
                case "2" -> handleViewLists();
                case "3" -> handleDeleteList();
                case "4" -> handleAddTask();
                case "5" -> handleViewTasksOfList();
                case "6" -> handleEditTask();
                case "7" -> handleChangeTaskStatus();
                case "8" -> handleDeleteTask();
                case "9" -> handleViewOverdueTasks();
                case "10" -> handleLogout();
                case "0" -> {
                    return false;
                }
                default -> out.println("گزینه نامعتبر است.");
            }
        } catch (RuntimeException e) {
            out.println("خطا: " + e.getMessage());
        }
        return true;
    }

    private void handleRegister() {
        String username = readLine("نام کاربری: ");
        String password = readLine("رمز عبور (حداقل ۸ نویسه): ");
        User user = authService.register(username, password);
        out.println("حساب کاربری با موفقیت ساخته شد. شناسه: " + user.getId() + " | نام کاربری: " + user.getUsername());
    }

    private void handleLogin() {
        String username = readLine("نام کاربری: ");
        String password = readLine("رمز عبور: ");
        User user = authService.login(username, password);
        out.println("ورود موفق. خوش آمدید، " + user.getUsername() + "!");
    }

    private void handleLogout() {
        authService.logout();
        out.println("از حساب کاربری خارج شدید.");
    }

    private void handleCreateList() {
        String name = readLine("نام فهرست (۱ تا ۴۰ نویسه): ");
        TaskList list = taskListService.createList(name);
        out.println("فهرست با موفقیت ایجاد شد. شناسه: " + list.getId() + " | نام: " + list.getName());
    }

    private void handleViewLists() {
        List<TaskListSummary> summaries = taskListService.getUserLists();
        if (summaries.isEmpty()) {
            out.println("هنوز فهرستی ندارید.");
            return;
        }
        out.println("فهرست‌های شما:");
        for (TaskListSummary summary : summaries) {
            out.println("شناسه: " + summary.id()
                    + " | نام: " + summary.name()
                    + " | کارهای انجام‌نشده: " + summary.incompleteCount());
        }
    }

    private void handleDeleteList() {
        long listId = readLong("شناسهٔ فهرست برای حذف: ");
        taskListService.deleteList(listId);
        out.println("فهرست با موفقیت حذف شد.");
    }

    private void handleAddTask() {
        long listId = readLong("شناسهٔ فهرست: ");
        String title = readLine("عنوان کار (۱ تا ۸۰ نویسه): ");
        String priorityInput = readLine("اولویت (1: کم، 2: متوسط، 3: زیاد): ");
        String dueDateInput = readLine("مهلت میلادی YYYY-MM-DD (اختیاری، برای بدون مهلت Enter بزنید): ");

        Priority priority = Priority.fromInput(priorityInput);
        Task task = taskService.addTask(listId, title, priority, dueDateInput);
        out.println("کار با موفقیت اضافه شد. شناسه: " + task.getId());
    }

    private void handleViewTasksOfList() {
        long listId = readLong("شناسهٔ فهرست: ");
        List<Task> tasks = taskService.getTasksOfList(listId);
        if (tasks.isEmpty()) {
            out.println("این فهرست خالی است.");
            return;
        }
        for (Task task : tasks) {
            String dueText = (task.getDueDate() == null) ? "بدون مهلت" : task.getDueDate().toString();
            out.println("شناسه: " + task.getId()
                    + " | عنوان: " + task.getTitle()
                    + " | اولویت: " + task.getPriority().getPersianLabel()
                    + " | مهلت: " + dueText
                    + " | وضعیت: " + task.getStatus().getPersianLabel());
        }
    }

    private void handleEditTask() {
        long taskId = readLong("شناسهٔ کار برای ویرایش: ");
        Task existing = taskService.getOwnedTask(taskId);
        if (!existing.isPending()) {
            out.println("خطا: فقط کارهای انجام‌نشده قابل ویرایش هستند.");
            return;
        }

        String titleInput = readLine("عنوان جدید (برای بدون تغییر Enter بزنید): ");
        String priorityInput = readLine("اولویت جدید [1: کم، 2: متوسط، 3: زیاد] (برای بدون تغییر Enter بزنید): ");
        String dueDateInput = readLine("مهلت جدید YYYY-MM-DD (Enter برای بدون تغییر، - برای حذف مهلت): ");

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
        out.println("کار با موفقیت ویرایش شد.");
    }

    private void handleChangeTaskStatus() {
        long taskId = readLong("شناسهٔ کار: ");
        String statusInput = readLine("وضعیت جدید (1: انجام‌شده، 2: انجام‌نشده): ");
        TaskStatus targetStatus = parseStatusInput(statusInput);
        Task updated = taskService.changeTaskStatus(taskId, targetStatus);
        out.println("وضعیت کار به «" + updated.getStatus().getPersianLabel() + "» تغییر کرد.");
    }

    private void handleDeleteTask() {
        long taskId = readLong("شناسهٔ کار برای حذف: ");
        Task task = taskService.getOwnedTask(taskId);
        String confirm = readLine("آیا از حذف کار «" + task.getTitle() + "» مطمئن هستید؟ (y/n): ");
        if (isConfirmed(confirm)) {
            taskService.deleteTask(taskId);
            out.println("کار با موفقیت حذف شد.");
        } else {
            out.println("حذف کار لغو شد.");
        }
    }

    private void handleViewOverdueTasks() {
        List<OverdueTaskItem> overdueItems = taskService.getOverdueTasks();
        if (overdueItems.isEmpty()) {
            out.println("کار عقب‌افتاده‌ای وجود ندارد.");
            return;
        }
        out.println("کارهای عقب‌افتاده:");
        for (OverdueTaskItem item : overdueItems) {
            Task t = item.task();
            out.println("شناسه: " + t.getId()
                    + " | فهرست: " + item.listName()
                    + " | عنوان: " + t.getTitle()
                    + " | اولویت: " + t.getPriority().getPersianLabel()
                    + " | مهلت: " + t.getDueDate());
        }
    }

    private TaskStatus parseStatusInput(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("وضعیت واردشده نامعتبر است.");
        }
        return switch (raw.trim().toLowerCase()) {
            case "1", "done", "انجام‌شده", "انجام شده" -> TaskStatus.DONE;
            case "2", "pending", "انجام‌نشده", "انجام نشده" -> TaskStatus.PENDING;
            default -> throw new IllegalArgumentException("وضعیت واردشده نامعتبر است. عدد 1 یا 2 را وارد کنید.");
        };
    }

    private boolean isConfirmed(String input) {
        if (input == null) {
            return false;
        }
        String normalized = input.trim().toLowerCase();
        return normalized.equals("y") || normalized.equals("yes")
                || normalized.equals("بله") || normalized.equals("آره");
    }

    private long readLong(String prompt) {
        String raw = readLine(prompt);
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("شناسه باید یک عدد معتبر باشد.");
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("شناسه باید یک عدد معتبر باشد.");
        }
    }

    private String readLine(String prompt) {
        out.print(prompt);
        if (!scanner.hasNextLine()) {
            return null;
        }
        return scanner.nextLine();
    }
}
