package com.futuretech.support.api.dto;

import java.util.UUID;

public record StaffMemberDTO(
    UUID id,
    String name,
    String email,
    long activeTicketCount
) {}
