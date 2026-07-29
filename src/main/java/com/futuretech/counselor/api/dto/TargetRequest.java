package com.futuretech.counselor.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class TargetRequest {
    @NotNull
    private UUID userId;
    @NotBlank
    private String targetType;
    @NotBlank
    private String month;
    private int targetCount;
}
