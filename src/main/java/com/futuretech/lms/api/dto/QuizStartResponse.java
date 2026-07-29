package com.futuretech.lms.api.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record QuizStartResponse(
    UUID attemptId,
    String status,
    LocalDateTime startedAt,
    boolean completed,
    BigDecimal score,
    List<BreakdownItem> quizBreakdown,
    List<QuizQuestionResponse> questions
) {
    public record BreakdownItem(
        String questionText,
        String selectedOption,
        String correctOption,
        BigDecimal marks,
        BigDecimal score
    ) {}
}
