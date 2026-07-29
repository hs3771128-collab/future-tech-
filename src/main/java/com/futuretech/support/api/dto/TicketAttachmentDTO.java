package com.futuretech.support.api.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record TicketAttachmentDTO(
    UUID id,
    UUID ticketId,
    String fileName,
    long fileSize,
    String contentType,
    String uploadedByName,
    LocalDateTime createdAt,
    String downloadUrl
) {}
