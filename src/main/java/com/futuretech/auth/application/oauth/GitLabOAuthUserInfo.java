package com.futuretech.auth.application.oauth;

import com.futuretech.auth.domain.OAuthProvider;

import java.util.Map;

public class GitLabOAuthUserInfo implements OAuthUserInfo {

    private final Map<String, Object> attributes;

    public GitLabOAuthUserInfo(Map<String, Object> attributes) {
        this.attributes = attributes;
    }

    @Override
    public OAuthProvider getProvider() {
        return OAuthProvider.GITLAB;
    }

    @Override
    public String getProviderUserId() {
        Object id = attributes.get("id");
        return id != null ? String.valueOf(id) : null;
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
        return (String) attributes.get("username");
    }

    @Override
    public String getAvatarUrl() {
        return (String) attributes.get("avatar_url");
    }

    @Override
    public Map<String, Object> getAttributes() {
        return attributes;
    }
}
