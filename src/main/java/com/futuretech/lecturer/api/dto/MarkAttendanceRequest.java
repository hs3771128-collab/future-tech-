package com.futuretech.lecturer.api.dto;

import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record MarkAttendanceRequest(
    @NotNull UUID lectureId,
    @NotNull List<UUID> presentStudentIds
) {}
