package com.futuretech.counselor.api.dto;

public record PipelineResponse(
    long newLeads,
    long assigned,
    long contacted,
    long followUpScheduled,
    long visitedCampus,
    long converted,
    long lost
) {}
