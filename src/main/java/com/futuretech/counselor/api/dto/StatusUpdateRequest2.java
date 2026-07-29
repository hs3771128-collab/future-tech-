package com.futuretech.counselor.api.dto;

import jakarta.validation.constraints.NotBlank;

public record StatusUpdateRequest2(
    @NotBlank String status
) {}
