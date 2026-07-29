package com.futuretech.counselor.api.dto;

public record DashboardStatsResponse(
    int assignedLeads,
    long newLeads,
    long contactedLeads,
    long convertedLeads,
    int pendingFollowUps,
    int monthlyTargets
) {}
