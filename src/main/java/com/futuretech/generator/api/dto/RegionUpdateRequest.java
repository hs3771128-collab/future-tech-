package com.futuretech.generator.api.dto;

import java.util.UUID;

public record RegionUpdateRequest(
    String regionName,
    String territory,
    UUID assignedToId
) {}
