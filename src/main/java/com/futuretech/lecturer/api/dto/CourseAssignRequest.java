package com.futuretech.lecturer.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CourseAssignRequest(
    @NotNull UUID subjectId,
    @NotBlank String semesterCode
) {}
