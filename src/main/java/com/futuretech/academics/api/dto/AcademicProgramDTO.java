package com.futuretech.academics.api.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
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
    LocalDateTime updatedAt
) {
    // Backward compatibility constructor
    public AcademicProgramDTO(UUID id, String programCode, String programName, int totalCredits, BigDecimal programFee, int durationYears, boolean active) {
        this(id, programName, programCode, null, durationYears, totalCredits, programFee, active, null, null);
    }
}
