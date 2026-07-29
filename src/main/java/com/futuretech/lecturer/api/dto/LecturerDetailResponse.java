package com.futuretech.lecturer.api.dto;

import com.futuretech.lecturer.domain.CourseAssignment;
import com.futuretech.lecturer.domain.Lecturer;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record LecturerDetailResponse(
    UUID id,
    UUID userId,
    String name,
    String email,
    String department,
    String designation,
    String phone,
    boolean active,
    LocalDateTime createdAt,
    List<LecturerAssignmentResponse> assignments
) {
    public static LecturerDetailResponse from(Lecturer lecturer, List<CourseAssignment> assignments) {
        return new LecturerDetailResponse(
            lecturer.getId(),
            lecturer.getUserId(),
            lecturer.getName(),
            lecturer.getEmail(),
            lecturer.getDepartment(),
            lecturer.getDesignation(),
            lecturer.getPhone(),
            lecturer.isActive(),
            lecturer.getCreatedAt(),
            assignments.stream().map(LecturerAssignmentResponse::from).toList()
        );
    }
}
