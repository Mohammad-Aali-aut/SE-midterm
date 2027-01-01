package com.todo.model;

import com.todo.exception.ValidationException;

public enum Priority {
    LOW("کم"),
    MEDIUM("متوسط"),
    HIGH("زیاد");

    private final String persianLabel;

    Priority(String persianLabel) {
        this.persianLabel = persianLabel;
    }

    public String getPersianLabel() {
        return persianLabel;
    }

    public static Priority fromInput(String raw) {
        if (raw == null) {
            throw new ValidationException("اولویت نامعتبر است. یکی از مقادیر کم، متوسط یا زیاد را وارد کنید.");
        }
        String normalized = raw.trim().toLowerCase();
        return switch (normalized) {
            case "1", "low", "کم" -> LOW;
            case "2", "medium", "متوسط" -> MEDIUM;
            case "3", "high", "زیاد" -> HIGH;
            default -> throw new ValidationException("اولویت نامعتبر است. یکی از مقادیر کم، متوسط یا زیاد را وارد کنید.");
        };
    }
}
