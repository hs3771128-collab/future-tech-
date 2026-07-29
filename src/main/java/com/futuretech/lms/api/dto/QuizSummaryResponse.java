package com.futuretech.lms.api.dto;

import com.futuretech.lms.domain.Quiz;
import java.math.BigDecimal;
import java.util.UUID;

public record QuizSummaryResponse(
    UUID id,
    String title,
    String description,
    int timeLimitMinutes,
    BigDecimal maxMarks,
    boolean active
) {
    public static QuizSummaryResponse from(Quiz quiz) {
        return new QuizSummaryResponse(
            quiz.getId(),
            quiz.getTitle(),
            quiz.getDescription(),
            quiz.getTimeLimitMinutes(),
            quiz.getMaxMarks(),
            quiz.isActive()
        );
    }
}
