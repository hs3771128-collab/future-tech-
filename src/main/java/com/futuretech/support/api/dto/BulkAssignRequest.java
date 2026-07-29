package com.futuretech.support.api.dto;

import java.util.List;
import java.util.UUID;

public record BulkAssignRequest(
    List<UUID> ticketIds,
    UUID supportUserId
) {}
