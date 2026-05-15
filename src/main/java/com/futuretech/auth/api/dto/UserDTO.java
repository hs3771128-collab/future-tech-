package com.futuretech.auth.api.dto;

import java.util.Set;
import java.util.UUID;

public record UserDTO(
    UUID id,
    String username,
    String email,
    Set<String> roles,
    boolean enabled
) {}
