package com.futuretech.lms.api.dto;

import com.futuretech.lms.domain.QuizQuestion;
import java.math.BigDecimal;
import java.util.UUID;

public record QuizQuestionResponse(
    UUID id,
    String questionText,
    String optionA,
    String optionB,
    String optionC,
    String optionD,
    BigDecimal marks
) {
    public static QuizQuestionResponse from(QuizQuestion q) {
        return new QuizQuestionResponse(
            q.getId(),
            q.getQuestionText(),
            q.getOptionA(),
            q.getOptionB(),
            q.getOptionC(),
            q.getOptionD(),
            q.getMarks()
        );
    }
}
