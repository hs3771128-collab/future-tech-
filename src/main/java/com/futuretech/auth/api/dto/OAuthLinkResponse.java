package com.futuretech.auth.api.dto;

public record OAuthLinkResponse(
    boolean success,
    String message,
    String redirect
) {
    public static OAuthLinkResponse success(String redirect) {
        return new OAuthLinkResponse(true, null, redirect);
    }

    public static OAuthLinkResponse error(String message) {
        return new OAuthLinkResponse(false, message, null);
    }
}
