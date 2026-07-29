package com.futuretech.lms.api.dto;

import com.futuretech.lms.domain.Assignment;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record AssignmentSummaryResponse(
    UUID id,
    String title,
    String description,
    BigDecimal maxMarks,
    LocalDateTime dueDate
) {
    public static AssignmentSummaryResponse from(Assignment assignment) {
        return new AssignmentSummaryResponse(
            assignment.getId(),
            assignment.getTitle(),
            assignment.getDescription(),
            assignment.getMaxMarks(),
            assignment.getDueDate()
        );
    }
}
