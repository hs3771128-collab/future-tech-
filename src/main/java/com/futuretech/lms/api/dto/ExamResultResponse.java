package com.futuretech.lms.api.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ExamResultResponse(
    UUID attemptId,
    BigDecimal score,
    String status,
    LocalDateTime startedAt,
    LocalDateTime submittedAt,
    List<ExamStartResponse.BreakdownItem> examBreakdown
) {}
