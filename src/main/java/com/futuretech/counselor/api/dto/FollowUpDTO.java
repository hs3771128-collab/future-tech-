package com.futuretech.counselor.api.dto;

public record FollowUpDTO(
    String id,
    String leadId,
    String leadName,
    String followUpType,
    String notes,
    String outcome,
    String nextFollowUpDate,
    String createdAt
) {}
