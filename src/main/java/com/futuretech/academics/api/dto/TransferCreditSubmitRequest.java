package com.futuretech.academics.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record TransferCreditSubmitRequest(

    @NotNull(message = "Student ID is required")
    String studentId,

    @NotBlank(message = "Prior institution name is required")
    String priorInstitution,

    @Min(value = 1, message = "Total credits claimed must be at least 1")
    int totalCreditsClaimed,

    String transcriptFileUrl
) {}
