package com.futuretech.auth.domain.exception;

public class RateLimitExceededException extends RuntimeException {
    public RateLimitExceededException(String message) {
        super(message);
    }

    public static RateLimitExceededException passwordReset() {
        return new RateLimitExceededException("Too many password reset requests. Please try again later.");
    }

    public static RateLimitExceededException emailVerification() {
        return new RateLimitExceededException("Too many verification requests. Please try again later.");
    }
}
