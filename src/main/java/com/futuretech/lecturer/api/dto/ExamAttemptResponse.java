package com.futuretech.lecturer.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ExamAttemptResponse(
    UUID id,
    String studentName,
    String studentRoll,
    BigDecimal totalScore,
    String submittedAt
) {}
