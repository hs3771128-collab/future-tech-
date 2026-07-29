package com.futuretech.shared.domain.lockout;

public enum LockoutReason {
    TOO_MANY_FAILED_ATTEMPTS,
    ADMIN_DISABLED,
    PERMANENT_LOCK
}
