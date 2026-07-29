package com.futuretech.support.api.dto;

import java.util.UUID;

public record FeedbackSubmitRequest(
    UUID ticketId,
    int rating,
    String comment
) {}
