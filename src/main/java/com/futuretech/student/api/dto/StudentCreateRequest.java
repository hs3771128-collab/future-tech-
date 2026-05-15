package com.futuretech.student.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;
import java.util.UUID;

public record StudentCreateRequest(
    @NotBlank(message = "Name is required")
    String name,
    
    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    String email,
    
    @NotNull(message = "Intermediate marks are required")
    @Positive(message = "Intermediate marks must be positive")
    Double intermediateMarks,
    
    @NotBlank(message = "Prior qualification is required")
    String priorQualification,
    
    @NotNull(message = "Age is required")
    @Positive(message = "Age must be positive")
    Integer age,
    
    @NotNull(message = "Date of birth is required")
    LocalDate dateOfBirth,
    
    @NotBlank(message = "Admission type is required")
    String admissionType,
    
    @NotNull(message = "Entry semester is required")
    @Positive(message = "Entry semester must be positive")
    Integer entrySemester,
    
    Integer transferCredits,
    
    String admittedProgramId,
    
    @NotBlank(message = "User ID is required")
    String userId
) {}
