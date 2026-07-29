package com.futuretech.lecturer.application.mapper;

import com.futuretech.lecturer.api.dto.CourseAssignmentDTO;
import com.futuretech.lecturer.api.dto.LecturerDTO;
import com.futuretech.lecturer.domain.CourseAssignment;
import com.futuretech.lecturer.domain.Lecturer;

public final class LecturerMapper {

    private LecturerMapper() {}

    public static LecturerDTO toDTO(Lecturer lecturer) {
        return new LecturerDTO(
                lecturer.getId(),
                lecturer.getUserId(),
                lecturer.getName(),
                lecturer.getEmail(),
                lecturer.getDepartment(),
                lecturer.getDesignation(),
                lecturer.getPhone(),
                lecturer.isActive(),
                lecturer.getCreatedAt()
        );
    }

    public static CourseAssignmentDTO toCourseAssignmentDTO(CourseAssignment ca, String lecturerName,
                                                             String subjectCode, String subjectName) {
        return CourseAssignmentDTO.from(ca, lecturerName, subjectCode, subjectName);
    }
}
