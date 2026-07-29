package com.futuretech.lms.api.dto;

import com.futuretech.lms.domain.Exam;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record ExamSummaryResponse(
    UUID id,
    String examType,
    String title,
    String description,
    int timeLimitMinutes,
    BigDecimal maxMarks,
    LocalDate examDate,
    LocalTime startTime,
    String location,
    boolean active
) {
    public static ExamSummaryResponse from(Exam exam) {
        return new ExamSummaryResponse(
            exam.getId(),
            exam.getExamType(),
            exam.getTitle(),
            exam.getDescription(),
            exam.getTimeLimitMinutes(),
            exam.getMaxMarks(),
            exam.getExamDate(),
            exam.getStartTime(),
            exam.getLocation(),
            exam.isActive()
        );
    }
}
