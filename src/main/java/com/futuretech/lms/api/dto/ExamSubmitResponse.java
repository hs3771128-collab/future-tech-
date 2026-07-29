package com.futuretech.lms.api.dto;

import java.util.UUID;

public record ExamSubmitResponse(
    String message
) {
    public static ExamSubmitResponse success() {
        return new ExamSubmitResponse("Exam submitted successfully");
    }
}
