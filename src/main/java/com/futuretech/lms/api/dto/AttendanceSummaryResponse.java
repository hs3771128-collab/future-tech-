package com.futuretech.lms.api.dto;

import java.util.List;

public record AttendanceSummaryResponse(
    double percentage,
    long present,
    long total,
    boolean eligible
) {
    public static AttendanceSummaryResponse from(java.util.Map<String, Object> map) {
        return new AttendanceSummaryResponse(
            ((Number) map.get("percentage")).doubleValue(),
            ((Number) map.get("present")).longValue(),
            ((Number) map.get("total")).longValue(),
            (Boolean) map.get("eligible")
        );
    }
}
