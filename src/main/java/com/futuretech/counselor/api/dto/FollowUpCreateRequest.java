package com.futuretech.counselor.api.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;

public record FollowUpCreateRequest(
    @NotBlank String leadId,
    @NotBlank String followUpType,
    String notes,
    String outcome,
    LocalDate nextFollowUpDate
) {}
