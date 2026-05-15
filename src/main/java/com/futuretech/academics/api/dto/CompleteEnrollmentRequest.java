package com.futuretech.academics.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.Set;
import java.util.UUID;

/**
 * Request DTO for completing enrollment in a single transaction.
 * This combines initiation, subject selection, and invoice generation.
 */
public record CompleteEnrollmentRequest(
    @NotNull(message = "Student ID is required")
    String studentId,
    
    @NotNull(message = "Program ID is required")
    String programId,
    
    @NotNull(message = "Entry semester is required")
    @Min(value = 1, message = "Entry semester must be at least 1")
    Integer entrySemester,
    
    @NotEmpty(message = "At least one subject must be selected")
    Set<UUID> subjectIds,
    
    String admissionType
) {}
