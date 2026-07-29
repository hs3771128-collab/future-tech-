package com.futuretech.shared.api.dto;

import jakarta.validation.constraints.NotNull;

public record TestimonialFeaturedRequest(
    @NotNull Boolean featured
) {}
