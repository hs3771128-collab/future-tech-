package com.futuretech.shared.api.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record TestimonialResponse(
    UUID id,
    String studentName,
    String role,
    String quote,
    Integer starRating,
    String initials,
    Integer sortOrder,
    boolean active,
    boolean featured,
    LocalDateTime submittedAt,
    UUID studentId
) {}
