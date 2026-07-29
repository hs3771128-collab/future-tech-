package com.futuretech.support.api.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record TicketCommentDTO(
    UUID id,
    UUID ticketId,
    UUID authorId,
    String authorName,
    String message,
    boolean isInternal,
    LocalDateTime createdAt
) {}
