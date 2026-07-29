package com.futuretech.generator.api.dto;

import java.util.UUID;

public record RegionResponse(
    UUID id,
    String regionName,
    String territory,
    String assignedToName
) {
    public static RegionResponse from(com.futuretech.generator.domain.Region region) {
        return new RegionResponse(
            region.getId(),
            region.getRegionName(),
            region.getTerritory(),
            region.getAssignedTo() != null ? region.getAssignedTo().getUsername() : null
        );
    }
}
