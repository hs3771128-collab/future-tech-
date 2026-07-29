package com.futuretech.academics.api.dto;

import com.futuretech.academics.domain.enums.AdmissionType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

public record AcademicProgramDTO(
    UUID id,
    String programName,
    String programCode,
    String description,
    Integer durationYears,
    Integer totalCredits,
    BigDecimal programFee,
    boolean active,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    Integer creditsPerSemester,
    Integer minCreditsPerSemester,
    BigDecimal lateEnrollmentFee,
    Integer maxSeats,
    BigDecimal minimumMarks,
    LocalDate enrollmentStartDate,
    LocalDate enrollmentEndDate,
    int enrolledCount,
    Set<AdmissionType> allowedAdmissionTypes
) {
    // Backward compatibility constructor
    public AcademicProgramDTO(UUID id, String programCode, String programName, int totalCredits, BigDecimal programFee, int durationYears, boolean active) {
        this(id, programName, programCode, null, durationYears, totalCredits, programFee, active, null, null, null, null, null, null, null, null, null, 0, Set.of());
    }
}
