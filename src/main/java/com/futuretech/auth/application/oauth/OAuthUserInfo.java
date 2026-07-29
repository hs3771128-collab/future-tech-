package com.futuretech.auth.application.oauth;

import com.futuretech.auth.domain.OAuthProvider;

import java.util.Map;

/**
 * Provider-agnostic OAuth user information.
 * Each provider implementation extracts the same fields
 * from provider-specific attribute maps.
 */
public interface OAuthUserInfo {

    OAuthProvider getProvider();

    String getProviderUserId();

    String getEmail();

    String getDisplayName();

    String getUsername();

    String getAvatarUrl();

    Map<String, Object> getAttributes();
}
