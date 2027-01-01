package com.todo;

import com.todo.cli.TodoCli;
import com.todo.model.Task;
import com.todo.model.TaskList;
import com.todo.model.User;
import com.todo.service.AuthService;
import com.todo.service.TaskListService;
import com.todo.service.TaskService;

import java.util.LinkedHashMap;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        Map<Long, User> users = new LinkedHashMap<>();
        Map<Long, TaskList> lists = new LinkedHashMap<>();
        Map<Long, Task> tasks = new LinkedHashMap<>();

        AuthService authService = new AuthService(users);
        TaskListService taskListService = new TaskListService(lists, tasks, authService);
        TaskService taskService = new TaskService(lists, tasks, authService);

        TodoCli cli = new TodoCli(authService, taskListService, taskService);
        cli.start();
    }
}
