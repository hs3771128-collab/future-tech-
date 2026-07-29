package com.futuretech.lms.api.dto;

import com.futuretech.lms.domain.ExamQuestion;
import java.math.BigDecimal;
import java.util.UUID;

public record ExamQuestionResponse(
    UUID id,
    String questionText,
    String questionType,
    String optionA,
    String optionB,
    String optionC,
    String optionD,
    BigDecimal marks
) {
    public static ExamQuestionResponse from(ExamQuestion q) {
        return new ExamQuestionResponse(
            q.getId(),
            q.getQuestionText(),
            q.getQuestionType(),
            q.getOptionA(),
            q.getOptionB(),
            q.getOptionC(),
            q.getOptionD(),
            q.getMarks()
        );
    }
}
