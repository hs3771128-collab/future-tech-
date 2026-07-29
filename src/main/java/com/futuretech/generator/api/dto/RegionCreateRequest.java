package com.futuretech.generator.api.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

public record RegionCreateRequest(
    @NotBlank String regionName,
    String territory,
    UUID assignedToId
) {}
