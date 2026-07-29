package com.futuretech.shared.api.dto;

import java.util.UUID;

public record FeatureResponse(
    UUID id,
    String title,
    String description,
    String icon,
    Integer sortOrder,
    boolean active
) {}
