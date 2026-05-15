package com.futuretech.academics.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record EnrollmentInitiateRequest(
    @NotNull(message = "Student ID is required")
    String studentId,
    
    @NotNull(message = "Program ID is required")
    String programId,
    
    @NotNull(message = "Entry semester is required")
    @Min(value = 1, message = "Entry semester must be at least 1")
    Integer entrySemester
) {}
