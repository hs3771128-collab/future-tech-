package com.futuretech.auth.api.dto;

public record OAuthUnlinkResponse(
    boolean success,
    String message
) {
    public static OAuthUnlinkResponse success(String message) {
        return new OAuthUnlinkResponse(true, message);
    }

    public static OAuthUnlinkResponse error(String message) {
        return new OAuthUnlinkResponse(false, message);
    }
}
