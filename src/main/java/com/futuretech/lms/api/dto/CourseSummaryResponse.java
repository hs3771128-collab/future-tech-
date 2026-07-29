package com.futuretech.lms.api.dto;

import com.futuretech.academics.domain.Subject;
import java.util.UUID;

public record CourseSummaryResponse(
    UUID id,
    String subjectCode,
    String subjectName,
    int creditHours,
    int semesterNumber,
    String lecturerName
) {
    public static CourseSummaryResponse from(Subject subject, String lecturerName) {
        return new CourseSummaryResponse(
            subject.getId(),
            subject.getSubjectCode(),
            subject.getSubjectName(),
            subject.getCreditHours(),
            subject.getSemesterNumber(),
            lecturerName
        );
    }
}
