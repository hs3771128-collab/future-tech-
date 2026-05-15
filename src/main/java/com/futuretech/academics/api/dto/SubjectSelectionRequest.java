package com.futuretech.academics.api.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.Set;
import java.util.UUID;

public record SubjectSelectionRequest(
    @NotNull(message = "Enrollment ID is required")
    UUID enrollmentId,
    
    @NotEmpty(message = "At least one subject must be selected")
    Set<UUID> subjectIds
) {}
