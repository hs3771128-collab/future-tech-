package com.futuretech.shared.api.dto;

public record TestimonialUpdateRequest(
    String studentName,
    String role,
    String quote,
    Integer starRating,
    String initials,
    Integer sortOrder,
    Boolean active
) {}
