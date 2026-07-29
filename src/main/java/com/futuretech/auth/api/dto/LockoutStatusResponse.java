package com.futuretech.auth.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record LockoutStatusResponse(
    boolean locked,
    int failedAttempts,
    String lockedUntil,
    long minutesRemaining
) {
    public static LockoutStatusResponse unlocked() {
        return new LockoutStatusResponse(false, 0, null, 0);
    }
}
