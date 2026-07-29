package com.futuretech.support.api.dto;

import java.util.List;

public record TicketPageResponse(
    List<TicketDTO> tickets,
    int page,
    int size,
    long totalElements,
    int totalPages
) {}
