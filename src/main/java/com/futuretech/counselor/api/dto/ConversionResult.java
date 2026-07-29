package com.futuretech.counselor.api.dto;

import java.util.UUID;

public record ConversionResult(
    UUID leadId,
    UUID studentId,
    UUID userId,
    UUID enrollmentId,
    String studentName,
    String rollNumber,
    String username,
    String temporaryPassword
) {}
