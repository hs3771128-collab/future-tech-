package com.futuretech.academics.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record SubjectCreateRequest(
    @NotNull(message = "Program ID is required")
    UUID programId,
    
    @NotBlank(message = "Subject code is required")
    String code,
    
    @NotBlank(message = "Subject name is required")
    String name,
    
    String description,
    
    @NotNull(message = "Credits is required")
    @Min(value = 1, message = "Credits must be at least 1")
    Integer credits,
    
    @NotNull(message = "Semester is required")
    @Min(value = 1, message = "Semester must be at least 1")
    Integer semester,
    
    boolean elective
) {
    public String subjectCode() {
        return code.toUpperCase(); // Ensure subject code is stored in uppercase
    }

    public String subjectName() {
        return name.trim(); // Trim whitespace from subject name
    }

    public int creditHours() {
        return credits; // Return the number of credits as credit hours
    }

    public int semesterNumber() {
        return semester; // Return the semester number
    }

    public boolean active() {
        return true; // New subjects are active by default
    }
}
