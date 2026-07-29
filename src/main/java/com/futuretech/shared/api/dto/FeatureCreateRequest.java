package com.futuretech.shared.api.dto;

import jakarta.validation.constraints.NotBlank;

public record FeatureCreateRequest(
    @NotBlank String title,
    String description,
    String icon,
    Integer sortOrder
) {}
