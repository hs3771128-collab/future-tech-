package com.futuretech.auth.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record LockoutListItemDTO(
    String id,
    String userId,
    String email,
    String username,
    int failedAttempts,
    String lockedUntil,
    long minutesRemaining,
    boolean locked,
    boolean permanentlyLocked,
    String lockReason
) {
}
