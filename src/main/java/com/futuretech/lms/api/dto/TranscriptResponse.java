package com.futuretech.lms.api.dto;

import com.futuretech.student.domain.Student;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record TranscriptResponse(
    Student student,
    Map<Integer, Object> semesterGpas,
    Map<Integer, List<TranscriptSubjectEntry>> semesterSubjects,
    BigDecimal cumulativeGpa,
    int totalCreditsEarned,
    int totalCreditsAttempted
) {
    public record TranscriptSubjectEntry(
        String subjectCode,
        String subjectName,
        int creditHours,
        BigDecimal totalMarks,
        BigDecimal maxMarks,
        BigDecimal percentage,
        String letterGrade,
        BigDecimal gpaPoints,
        String status
    ) {}
}
