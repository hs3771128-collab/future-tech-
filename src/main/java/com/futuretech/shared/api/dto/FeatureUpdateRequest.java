package com.futuretech.shared.api.dto;

public record FeatureUpdateRequest(
    String title,
    String description,
    String icon,
    Integer sortOrder,
    Boolean active
) {}
