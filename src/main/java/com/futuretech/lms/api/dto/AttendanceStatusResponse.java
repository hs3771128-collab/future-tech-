package com.futuretech.lms.api.dto;

import java.util.UUID;

public record AttendanceStatusResponse(
    boolean recorded,
    String status
) {}
