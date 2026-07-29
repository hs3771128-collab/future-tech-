package com.futuretech.lms.api.dto;

import com.futuretech.student.domain.Student;
import java.util.List;
import java.util.Map;

public record PerformanceReportResponse(
    Student student,
    List<Map<String, Object>> subjects
) {}
