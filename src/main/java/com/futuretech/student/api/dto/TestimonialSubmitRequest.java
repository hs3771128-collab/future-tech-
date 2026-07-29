package com.futuretech.student.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;

public record TestimonialSubmitRequest(
    @NotBlank String quote,
    @NotNull @Min(1) @Max(5) Integer starRating
) {}
