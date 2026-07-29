package com.futuretech.auth.domain.exception;

public class InvalidTokenException extends RuntimeException {
    public InvalidTokenException(String message) {
        super(message);
    }

    public static InvalidTokenException passwordReset() {
        return new InvalidTokenException("Invalid or expired reset token.");
    }

    public static InvalidTokenException pinCode() {
        return new InvalidTokenException("Invalid or expired reset code.");
    }

    public static InvalidTokenException emailVerification() {
        return new InvalidTokenException("Invalid or expired verification token.");
    }
}
