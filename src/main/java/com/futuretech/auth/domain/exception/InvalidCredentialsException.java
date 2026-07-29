package com.futuretech.auth.domain.exception;

public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException(String message) {
        super(message);
    }

    public static InvalidCredentialsException invalid() {
        return new InvalidCredentialsException("Invalid email or password");
    }
}
