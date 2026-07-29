package com.futuretech.lecturer.api.dto;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record GradeSubmissionRequest(
    @NotNull BigDecimal marks,
    String feedback
) {}
