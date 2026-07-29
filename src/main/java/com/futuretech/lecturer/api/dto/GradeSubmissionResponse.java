package com.futuretech.lecturer.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record GradeSubmissionResponse(
    UUID id,
    BigDecimal marks,
    String feedback
) {}
