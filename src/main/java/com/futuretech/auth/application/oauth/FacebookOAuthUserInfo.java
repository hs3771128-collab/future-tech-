package com.futuretech.auth.application.oauth;

import com.futuretech.auth.domain.OAuthProvider;

import java.util.Map;

public class FacebookOAuthUserInfo implements OAuthUserInfo {

    private final Map<String, Object> attributes;

    public FacebookOAuthUserInfo(Map<String, Object> attributes) {
        this.attributes = attributes;
    }

    @Override
    public OAuthProvider getProvider() {
        return OAuthProvider.FACEBOOK;
    }

    @Override
    public String getProviderUserId() {
        return (String) attributes.get("id");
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
        String name = getDisplayName();
        if (name != null) {
            return name.toLowerCase().replaceAll("\\s+", ".");
        }
        return getProviderUserId();
    }

    @Override
    public String getAvatarUrl() {
        String id = getProviderUserId();
        if (id != null) {
            return "https://graph.facebook.com/" + id + "/picture?type=large";
        }
        return null;
    }

    @Override
    public Map<String, Object> getAttributes() {
        return attributes;
    }
}
