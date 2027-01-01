package com.todo.model;

import com.todo.exception.BusinessRuleException;
import com.todo.exception.ValidationException;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

public class Task {
    private final long id;
    private final long listId;
    private TaskTitle title;
    private Priority priority;
    private DueDate dueDate;
    private TaskStatus status;

    public Task(long id, long listId, TaskTitle title, Priority priority, DueDate dueDate) {
        if (title == null) {
            throw new ValidationException("عنوان کار الزامی است.");
        }
        if (priority == null) {
            throw new ValidationException("اولویت الزامی است.");
        }
        this.id = id;
        this.listId = listId;
        this.title = title;
        this.priority = priority;
        this.dueDate = dueDate;
        this.status = TaskStatus.PENDING;
    }

    public long getId() {
        return id;
    }

    public long getListId() {
        return listId;
    }

    public TaskTitle getTitle() {
        return title;
    }

    public Priority getPriority() {
        return priority;
    }

    public Optional<DueDate> getDueDate() {
        return Optional.ofNullable(dueDate);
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

    public void edit(TaskTitle newTitle, Priority newPriority, DueDate newDueDate, LocalDate today) {
        if (status != TaskStatus.PENDING) {
            throw new BusinessRuleException("فقط کارهای انجام‌نشده قابل ویرایش هستند.");
        }
        if (newTitle == null) {
            throw new ValidationException("عنوان کار الزامی است.");
        }
        if (newPriority == null) {
            throw new ValidationException("اولویت الزامی است.");
        }
        if (newDueDate != null && !Objects.equals(newDueDate, this.dueDate) && newDueDate.isBefore(today)) {
            throw new ValidationException("مهلت باید از امروز (" + today + ") به بعد باشد.");
        }
        // all validations passed -> mutate atomically
        this.title = newTitle;
        this.priority = newPriority;
        this.dueDate = newDueDate;
    }

    public void changeStatus(TaskStatus newStatus) {
        if (newStatus == null) {
            throw new ValidationException("وضعیت جدید نامعتبر است.");
        }
        if (this.status == newStatus) {
            throw new BusinessRuleException("وضعیت کار همین اکنون «" + this.status.getPersianLabel() + "» است.");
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
