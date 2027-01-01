package com.todo.model;

import com.todo.exception.ValidationException;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Objects;

public final class DueDate implements Comparable<DueDate> {
    private static final DateTimeFormatter STRICT_ISO_DATE =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    private final LocalDate date;

    public DueDate(LocalDate date) {
        if (date == null) {
            throw new ValidationException("تاریخ مهلت نمی‌تواند خالی باشد.");
        }
        this.date = date;
    }

    public static DueDate parseStrict(String text) {
        if (text == null || text.trim().isEmpty()) {
            throw new ValidationException("تاریخ مهلت نامعتبر است. یک تاریخ معتبر میلادی با قالب YYYY-MM-DD وارد کنید.");
        }
        try {
            return new DueDate(LocalDate.parse(text.trim(), STRICT_ISO_DATE));
        } catch (DateTimeParseException e) {
            throw new ValidationException("تاریخ مهلت نامعتبر است. یک تاریخ معتبر میلادی با قالب YYYY-MM-DD وارد کنید.");
        }
    }

    public static DueDate ofFutureOrToday(LocalDate date, LocalDate today) {
        DueDate dueDate = new DueDate(date);
        if (dueDate.isBefore(today)) {
            throw new ValidationException("مهلت باید از امروز (" + today + ") به بعد باشد.");
        }
        return dueDate;
    }

    public LocalDate getDate() {
        return date;
    }

    public boolean isBefore(LocalDate other) {
        return date.isBefore(other);
    }

    @Override
    public int compareTo(DueDate other) {
        return this.date.compareTo(other.date);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof DueDate other)) return false;
        return date.equals(other.date);
    }

    @Override
    public int hashCode() {
        return Objects.hash(date);
    }

    @Override
    public String toString() {
        return date.toString();
    }
}
