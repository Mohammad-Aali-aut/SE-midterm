package com.todo.model;

import java.time.LocalDate;
import java.util.Objects;

public class Task {
    private final long id;
    private final long listId;
    private String title;
    private Priority priority;
    private LocalDate dueDate;
    private TaskStatus status;

    public Task(long id, long listId, String title, Priority priority, LocalDate dueDate) {
        this.id = id;
        this.listId = listId;
        this.title = validateTitle(title);
        if (priority == null) {
            throw new IllegalArgumentException("اولویت الزامی است.");
        }
        this.priority = priority;
        this.dueDate = dueDate;
        this.status = TaskStatus.PENDING;
    }

    public static String validateTitle(String rawTitle) {
        if (rawTitle == null) {
            throw new IllegalArgumentException("عنوان کار الزامی است.");
        }
        String trimmed = rawTitle.trim();
        if (trimmed.isEmpty() || trimmed.length() > 80) {
            throw new IllegalArgumentException("عنوان کار باید بین ۱ تا ۸۰ نویسه باشد.");
        }
        return trimmed;
    }

    public long getId() {
        return id;
    }

    public long getListId() {
        return listId;
    }

    public String getTitle() {
        return title;
    }

    public Priority getPriority() {
        return priority;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public boolean isDone() {
        return status == TaskStatus.DONE;
    }

    public boolean isPending() {
        return status == TaskStatus.PENDING;
    }

    public boolean isOverdue(LocalDate today) {
        return status == TaskStatus.PENDING && dueDate != null && dueDate.isBefore(today);
    }

    public void updateFields(String newTitle, Priority newPriority, LocalDate newDueDate) {
        if (status != TaskStatus.PENDING) {
            throw new IllegalStateException("فقط کارهای انجام‌نشده قابل ویرایش هستند.");
        }
        String validTitle = validateTitle(newTitle);
        if (newPriority == null) {
            throw new IllegalArgumentException("اولویت الزامی است.");
        }
        this.title = validTitle;
        this.priority = newPriority;
        this.dueDate = newDueDate;
    }

    public void changeStatus(TaskStatus newStatus) {
        if (newStatus == null) {
            throw new IllegalArgumentException("وضعیت جدید نامعتبر است.");
        }
        if (this.status == newStatus) {
            throw new IllegalStateException("وضعیت کار همین اکنون «" + this.status.getPersianLabel() + "» است.");
        }
        this.status = newStatus;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Task other)) return false;
        return id == other.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
