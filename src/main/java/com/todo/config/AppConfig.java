package com.todo.config;

import com.todo.cli.AuthCli;
import com.todo.cli.ConsoleIO;
import com.todo.cli.MainMenuCli;
import com.todo.cli.TaskCli;
import com.todo.cli.TaskListCli;
import com.todo.repository.TaskListRepository;
import com.todo.repository.TaskRepository;
import com.todo.repository.UserRepository;
import com.todo.repository.memory.InMemoryTaskListRepository;
import com.todo.repository.memory.InMemoryTaskRepository;
import com.todo.repository.memory.InMemoryUserRepository;
import com.todo.service.AuthService;
import com.todo.service.DateProvider;
import com.todo.service.InMemorySessionManager;
import com.todo.service.PasswordHasher;
import com.todo.service.Sha256PasswordHasher;
import com.todo.service.SystemDateProvider;
import com.todo.service.TaskListService;
import com.todo.service.TaskService;

import java.io.InputStream;
import java.io.PrintStream;

public final class AppConfig {
    private AppConfig() {
    }

    public static MainMenuCli createDefaultApp() {
        return createApp(System.in, System.out, new SystemDateProvider());
    }

    public static MainMenuCli createApp(InputStream in, PrintStream out, DateProvider dateProvider) {
        UserRepository userRepository = new InMemoryUserRepository();
        TaskListRepository taskListRepository = new InMemoryTaskListRepository();
        TaskRepository taskRepository = new InMemoryTaskRepository();

        PasswordHasher passwordHasher = new Sha256PasswordHasher();
        InMemorySessionManager sessionManager = new InMemorySessionManager();

        AuthService authService = new AuthService(userRepository, passwordHasher, sessionManager, sessionManager);
        TaskListService taskListService = new TaskListService(taskListRepository, taskRepository, sessionManager);
        TaskService taskService = new TaskService(taskListRepository, taskRepository, sessionManager, dateProvider);

        ConsoleIO io = new ConsoleIO(in, out);
        AuthCli authCli = new AuthCli(authService, io, io);
        TaskListCli taskListCli = new TaskListCli(taskListService, io, io);
        TaskCli taskCli = new TaskCli(taskService, io, io);

        return new MainMenuCli(authService, authCli, taskListCli, taskCli, io, io);
    }
}
