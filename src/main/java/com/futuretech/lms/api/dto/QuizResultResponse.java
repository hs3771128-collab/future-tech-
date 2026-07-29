package com.futuretech.lms.api.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record QuizResultResponse(
    UUID attemptId,
    BigDecimal score,
    String status,
    LocalDateTime startedAt,
    LocalDateTime submittedAt,
    List<QuizStartResponse.BreakdownItem> quizBreakdown
) {}
