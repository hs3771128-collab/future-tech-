package com.futuretech.auth.application.oauth;

import com.futuretech.auth.domain.OAuthProvider;

import java.util.Map;

public class AppleOAuthUserInfo implements OAuthUserInfo {

    private final Map<String, Object> attributes;

    public AppleOAuthUserInfo(Map<String, Object> attributes) {
        this.attributes = attributes;
    }

    @Override
    public OAuthProvider getProvider() {
        return OAuthProvider.APPLE;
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
        Object name = attributes.get("name");
        if (name instanceof Map) {
            Map<?, ?> nameParts = (Map<?, ?>) name;
            String firstName = (String) nameParts.get("firstName");
            String lastName = (String) nameParts.get("lastName");
            if (firstName != null && lastName != null) {
                return firstName + " " + lastName;
            }
            if (firstName != null) return firstName;
        }
        return null;
    }

    @Override
    public String getUsername() {
        String email = getEmail();
        if (email != null && email.contains("@")) {
            return email.substring(0, email.indexOf("@"));
        }
        return getProviderUserId();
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
