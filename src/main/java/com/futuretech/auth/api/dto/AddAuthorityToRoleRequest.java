package com.futuretech.auth.api.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AddAuthorityToRoleRequest(
    @NotNull UUID authorityId
) {
}
