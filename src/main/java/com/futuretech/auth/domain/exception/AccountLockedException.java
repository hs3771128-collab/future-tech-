package com.futuretech.auth.domain.exception;

import java.time.LocalDateTime;

public class AccountLockedException extends RuntimeException {
    private final int failedAttempts;
    private final LocalDateTime lockedUntil;
    private final long minutesRemaining;

    public AccountLockedException(String message, int failedAttempts, LocalDateTime lockedUntil, long minutesRemaining) {
        super(message);
        this.failedAttempts = failedAttempts;
        this.lockedUntil = lockedUntil;
        this.minutesRemaining = minutesRemaining;
    }

    public int getFailedAttempts() {
        return failedAttempts;
    }

    public LocalDateTime getLockedUntil() {
        return lockedUntil;
    }

    public long getMinutesRemaining() {
        return minutesRemaining;
    }
}
