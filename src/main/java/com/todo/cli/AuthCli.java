package com.todo.cli;

import com.todo.model.User;
import com.todo.service.AuthService;

import java.util.Objects;

public class AuthCli {
    private final AuthService authService;
    private final InputReader input;
    private final OutputWriter output;

    public AuthCli(AuthService authService, InputReader input, OutputWriter output) {
        this.authService = Objects.requireNonNull(authService, "authService");
        this.input = Objects.requireNonNull(input, "input");
        this.output = Objects.requireNonNull(output, "output");
    }

    public void handleRegister() {
        String username = input.readLine("نام کاربری: ");
        String password = input.readLine("رمز عبور (حداقل ۸ نویسه): ");
        User user = authService.register(username, password);
        output.println("حساب کاربری با موفقیت ساخته شد. شناسه: " + user.getId()
                + " | نام کاربری: " + user.getUsername());
    }

    public void handleLogin() {
        String username = input.readLine("نام کاربری: ");
        String password = input.readLine("رمز عبور: ");
        User user = authService.login(username, password);
        output.println("ورود موفق. خوش آمدید، " + user.getUsername() + "!");
    }

    public void handleLogout() {
        authService.logout();
        output.println("از حساب کاربری خارج شدید.");
    }
}
