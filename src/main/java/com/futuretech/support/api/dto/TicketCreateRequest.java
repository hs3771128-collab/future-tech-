package com.futuretech.support.api.dto;

import jakarta.validation.constraints.NotBlank;

public record TicketCreateRequest(
    @NotBlank String subject,
    String description,
    String priority,
    String category,
    String department,
    String campus,
    String building,
    String room,
    String deviceType,
    String studentId
) {}
