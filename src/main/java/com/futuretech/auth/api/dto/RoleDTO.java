package com.futuretech.auth.api.dto;

import java.util.UUID;

public record RoleDTO(
    UUID id,
    String name
) {}
