package com.futuretech.auth.api.dto;

import java.util.UUID;

public record AuthorityDTO(
    UUID id,
    String name,
    String description
) {}
