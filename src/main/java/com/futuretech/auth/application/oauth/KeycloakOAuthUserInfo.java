package com.futuretech.auth.application.oauth;

import com.futuretech.auth.domain.OAuthProvider;

import java.util.Map;

public class KeycloakOAuthUserInfo implements OAuthUserInfo {

    private final Map<String, Object> attributes;

    public KeycloakOAuthUserInfo(Map<String, Object> attributes) {
        this.attributes = attributes;
    }

    @Override
    public OAuthProvider getProvider() {
        return OAuthProvider.KEYCLOAK;
    }

    @Override
    public String getProviderUserId() {
        return (String) attributes.get("sub");
    }

    @Override
    public String getEmail() {
        return (String) attributes.get("email");
    }

    @Override
    public String getDisplayName() {
        return (String) attributes.get("name");
    }

    @Override
    public String getUsername() {
        return (String) attributes.get("preferred_username");
    }

    @Override
    public String getAvatarUrl() {
        return null;
    }

    @Override
    public Map<String, Object> getAttributes() {
        return attributes;
    }
}
