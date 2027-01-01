package com.todo.exception;

public class AuthenticationException extends DomainException {
    public AuthenticationException(String message) {
        super(message);
    }
}
