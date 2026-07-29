package com.futuretech.auth.api.dto;

import java.util.Set;
import java.util.UUID;

public record LoginResponse(
    UUID id,
    String username,
    String email,
    Set<String> roles,
    String token
) {}
