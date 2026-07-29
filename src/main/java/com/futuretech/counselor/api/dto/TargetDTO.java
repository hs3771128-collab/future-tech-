package com.futuretech.counselor.api.dto;

public record TargetDTO(
    String id,
    String targetType,
    int targetCount,
    int achievedCount,
    String month
) {}
