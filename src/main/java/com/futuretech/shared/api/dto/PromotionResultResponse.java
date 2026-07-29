package com.futuretech.shared.api.dto;

import java.util.UUID;

public record PromotionResultResponse(
    UUID studentId,
    String studentName,
    String rollNumber,
    int currentSemester,
    String status,
    String message
) {}
