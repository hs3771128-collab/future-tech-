package com.futuretech.lms.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record QuizSubmitResponse(
    String message,
    UUID attemptId,
    BigDecimal score,
    List<QuizStartResponse.BreakdownItem> quizBreakdown
) {}
