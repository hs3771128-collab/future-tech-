package com.futuretech.auth.api.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateAuthorityRequest(
    @NotBlank String name,
    String description
) {
}
