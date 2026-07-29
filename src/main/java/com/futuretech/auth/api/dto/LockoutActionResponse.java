package com.futuretech.auth.api.dto;

public record LockoutActionResponse(
    String userId,
    String email,
    String username
) {
}
