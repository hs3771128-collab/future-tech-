package com.futuretech.academics.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

public record AcademicProgramCreateRequest(
    @NotBlank(message = "Program name is required")
    String name,
    
    @NotBlank(message = "Program code is required")
    String code,
    
    String description,
    
    @NotNull(message = "Duration is required")
    @Min(value = 1, message = "Duration must be at least 1 year")
    Integer durationYears,
    
    @NotNull(message = "Total credits is required")
    @Min(value = 1, message = "Total credits must be at least 1")
    Integer totalCredits,
    
    BigDecimal programFee,

    boolean active,

    Integer creditsPerSemester,
    Integer minCreditsPerSemester,
    BigDecimal lateEnrollmentFee,
    Integer maxSeats,
    BigDecimal minimumMarks,
    LocalDate enrollmentStartDate,
    LocalDate enrollmentEndDate,
    Set<String> allowedAdmissionTypes
) {
    public String programCode() {
        return code.toUpperCase();
    }

    public String programName() {
        return name.trim();
    }
}
