package com.todo.exception;

public class NotFoundException extends DomainException {
    public static final String DEFAULT_MESSAGE = "مورد یافت نشد";

    public NotFoundException() {
        super(DEFAULT_MESSAGE);
    }
}
