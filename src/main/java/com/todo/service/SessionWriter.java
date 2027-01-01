package com.todo.service;

public interface SessionWriter {
    void login(long userId);

    void logout();
}
