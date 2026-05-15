package com.futuretech.academics.api.dto;

import com.futuretech.academics.domain.enums.EnrollmentStatus;
import jakarta.validation.constraints.NotNull;

public record EnrollmentStatusUpdateRequest(
    @NotNull(message = "Status is required")
    EnrollmentStatus status
) {}
