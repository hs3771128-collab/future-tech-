package com.futuretech.lecturer.api.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record SubmissionResponse(
    UUID id,
    String studentName,
    String studentRoll,
    String fileUrl,
    String submittedAt,
    BigDecimal marks,
    String feedback,
    String status
) {}
