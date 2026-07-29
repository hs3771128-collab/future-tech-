package com.futuretech.shared.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;

public record TestimonialCreateRequest(
    @NotBlank String studentName,
    String role,
    @NotBlank String quote,
    @NotNull @Min(1) @Max(5) Integer starRating,
    String initials
) {}
