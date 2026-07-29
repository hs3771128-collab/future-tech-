package com.futuretech.support.api.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record TicketSearchRequest(
    String search,
    String status,
    String priority,
    String category,
    UUID assignedTo,
    UUID reportedBy,
    LocalDateTime dateFrom,
    LocalDateTime dateTo,
    int page,
    int size,
    String sortBy,
    String sortDir
) {
    public TicketSearchRequest {
        if (page < 0) page = 0;
        if (size <= 0) size = 20;
        if (size > 100) size = 100;
        if (sortBy == null) sortBy = "createdAt";
        if (sortDir == null) sortDir = "desc";
    }
}
