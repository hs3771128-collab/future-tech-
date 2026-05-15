package com.futuretech.student.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CreditsUpdateRequest(
    @NotNull(message = "Credits is required")
    @Min(value = 0, message = "Credits cannot be negative")
    Integer credits
) {}
