package com.futuretech.counselor.api.dto;

import java.util.UUID;

public record PerformanceEntryResponse(
    UUID id,
    String name,
    long totalLeads,
    Long assignedLeads,
    Long conversions
) {}
