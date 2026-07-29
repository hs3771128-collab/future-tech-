package com.futuretech.generator.api.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.UUID;

@Data
public class RegionRequest {
    @NotBlank
    private String regionName;
    private String territory;
    private UUID assignedToId;
}
