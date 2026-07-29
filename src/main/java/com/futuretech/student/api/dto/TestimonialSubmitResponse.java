package com.futuretech.student.api.dto;

import java.util.UUID;

public record TestimonialSubmitResponse(
    UUID id,
    String message
) {}
