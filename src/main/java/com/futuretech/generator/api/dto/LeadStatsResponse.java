package com.futuretech.generator.api.dto;

import java.util.Map;

public record LeadStatsResponse(
    long total,
    long newLeads,
    long assigned,
    long contacted,
    long followUpScheduled,
    long visitedCampus,
    long converted,
    long lost,
    long fieldCollection,
    long websiteInquiry
) {}
