package com.futuretech.counselor.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class FollowUpRequest {
    @NotNull
    private String followUpType;
    @NotBlank
    private String notes;
    private String outcome;
    private LocalDate nextFollowUpDate;
}
