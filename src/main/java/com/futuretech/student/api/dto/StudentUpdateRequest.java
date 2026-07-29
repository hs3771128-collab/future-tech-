package com.futuretech.student.api.dto;

import com.futuretech.academics.domain.enums.AdmissionType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.UUID;

public record StudentUpdateRequest(
    @NotBlank(message = "Name is required")
    String name,
    
    @NotBlank(message = "Email is required")
    String email,
    
    Integer intermediateMarks,
    
    String priorQualification,
    
    String priorInstitution,
    
    @Min(value = 16, message = "Age must be at least 16")
    Integer age,
    
    LocalDate dateOfBirth,
    
    @NotNull(message = "Admission type is required")
    String admissionType,
    
    @Min(value = 1, message = "Entry semester must be at least 1")
    Integer entrySemester,
    
    Integer transferCredits,
    
    UUID admittedProgramId
) {}
