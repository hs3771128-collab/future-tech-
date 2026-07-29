package com.futuretech.lecturer.api.dto;

import com.futuretech.lecturer.domain.CourseAssignment;
import java.util.UUID;

public record LecturerAssignmentResponse(
    UUID id,
    UUID subjectId,
    String semesterCode,
    boolean active,
    String subjectName,
    String subjectCode
) {
    public static LecturerAssignmentResponse from(CourseAssignment ca) {
        return new LecturerAssignmentResponse(
            ca.getId(),
            ca.getSubjectId(),
            ca.getSemesterCode(),
            ca.isActive(),
            null,
            null
        );
    }

    public static LecturerAssignmentResponse from(CourseAssignment ca, String subjectName, String subjectCode) {
        return new LecturerAssignmentResponse(
            ca.getId(),
            ca.getSubjectId(),
            ca.getSemesterCode(),
            ca.isActive(),
            subjectName,
            subjectCode
        );
    }
}
