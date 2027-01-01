package com.todo.model;

public enum TaskStatus {
    PENDING("انجام‌نشده"),
    DONE("انجام‌شده");

    private final String persianLabel;

    TaskStatus(String persianLabel) {
        this.persianLabel = persianLabel;
    }

    public String getPersianLabel() {
        return persianLabel;
    }
}
