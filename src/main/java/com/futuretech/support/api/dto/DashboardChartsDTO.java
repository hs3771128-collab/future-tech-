package com.futuretech.support.api.dto;

import java.util.List;
import java.util.Map;

public record DashboardChartsDTO(
    Map<String, Long> ticketsByStatus,
    Map<String, Long> ticketsByPriority,
    List<String> dailyLabels,
    List<Long> dailyCounts,
    List<StaffWorkloadDTO> staffWorkload,
    long slaBreachedCount,
    long slaAtRiskCount,
    long slaMetCount
) {
    public record StaffWorkloadDTO(String name, long activeCount) {}
}
