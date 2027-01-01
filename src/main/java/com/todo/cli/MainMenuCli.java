package com.todo.cli;

import com.todo.exception.DataAccessException;
import com.todo.exception.DomainException;
import com.todo.model.User;
import com.todo.service.AuthService;

import java.util.Objects;

public class MainMenuCli {
    private final AuthService authService;
    private final AuthCli authCli;
    private final TaskListCli taskListCli;
    private final TaskCli taskCli;
    private final InputReader input;
    private final OutputWriter output;

    public MainMenuCli(AuthService authService,
                       AuthCli authCli,
                       TaskListCli taskListCli,
                       TaskCli taskCli,
                       InputReader input,
                       OutputWriter output) {
        this.authService = Objects.requireNonNull(authService, "authService");
        this.authCli = Objects.requireNonNull(authCli, "authCli");
        this.taskListCli = Objects.requireNonNull(taskListCli, "taskListCli");
        this.taskCli = Objects.requireNonNull(taskCli, "taskCli");
        this.input = Objects.requireNonNull(input, "input");
        this.output = Objects.requireNonNull(output, "output");
    }

    public void start() {
        output.println("=== سامانه مدیریت کارهای روزانه (To-Do List) ===");
        boolean running = true;
        while (running) {
            running = authService.isLoggedIn() ? handleUserMenu() : handleGuestMenu();
        }
        output.println("خدانگهدار.");
    }

    private boolean handleGuestMenu() {
        output.println();
        output.println("--- منوی مهمان ---");
        output.println("1. ثبت‌نام");
        output.println("2. ورود");
        output.println("0. خروج از برنامه");

        String choice = input.readLine("انتخاب شما: ");
        if (choice == null) {
            return false;
        }

        try {
            switch (choice.trim()) {
                case "1" -> authCli.handleRegister();
                case "2" -> authCli.handleLogin();
                case "0" -> {
                    return false;
                }
                default -> output.println("گزینه نامعتبر است.");
            }
        } catch (DomainException e) {
            output.println("خطا: " + e.getMessage());
        } catch (DataAccessException e) {
            output.println("خطای دسترسی به داده‌ها: " + e.getMessage());
        }
        return true;
    }

    private boolean handleUserMenu() {
        String username = authService.getCurrentUser()
                .map(User::getUsername)
                .map(Object::toString)
                .orElse("");

        output.println();
        output.println("--- منوی کاربر (" + username + ") ---");
        output.println("1. ایجاد فهرست");
        output.println("2. مشاهدهٔ فهرست‌ها");
        output.println("3. حذف فهرست");
        output.println("4. افزودن کار");
        output.println("5. مشاهدهٔ کارهای یک فهرست");
        output.println("6. ویرایش کار");
        output.println("7. تغییر وضعیت کار");
        output.println("8. حذف کار");
        output.println("9. مشاهدهٔ کارهای عقب‌افتاده");
        output.println("10. خروج از حساب کاربری");
        output.println("0. خروج از برنامه");

        String choice = input.readLine("انتخاب شما: ");
        if (choice == null) {
            return false;
        }

        try {
            switch (choice.trim()) {
                case "1" -> taskListCli.handleCreateList();
                case "2" -> taskListCli.handleViewLists();
                case "3" -> taskListCli.handleDeleteList();
                case "4" -> taskCli.handleAddTask();
                case "5" -> taskCli.handleViewTasksOfList();
                case "6" -> taskCli.handleEditTask();
                case "7" -> taskCli.handleChangeTaskStatus();
                case "8" -> taskCli.handleDeleteTask();
                case "9" -> taskCli.handleViewOverdueTasks();
                case "10" -> authCli.handleLogout();
                case "0" -> {
                    return false;
                }
                default -> output.println("گزینه نامعتبر است.");
            }
        } catch (DomainException e) {
            output.println("خطا: " + e.getMessage());
        } catch (DataAccessException e) {
            output.println("خطای دسترسی به داده‌ها: " + e.getMessage());
        }
        return true;
    }
}
