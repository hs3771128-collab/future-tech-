package com.futuretech.auth.api.dto;

public record SessionCheckResponse(String username, boolean authenticated) {
}
