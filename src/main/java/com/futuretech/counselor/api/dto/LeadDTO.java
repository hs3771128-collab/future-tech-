package com.futuretech.counselor.api.dto;

public record LeadDTO(
    String id,
    String studentName,
    String phone,
    String email,
    String city,
    String interestedProgram,
    String source,
    String status,
    String assignedToName,
    String regionName,
    String createdAt
) {}
