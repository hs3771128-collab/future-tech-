package com.futuretech.lecturer.api.dto;

import java.util.UUID;

public record CourseStudentResponse(
    UUID id,
    String name,
    String rollNumber,
    String email
) {}
