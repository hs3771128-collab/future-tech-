package com.futuretech.auth.domain;

public enum OAuthProvider {
    GITHUB("github"),
    GOOGLE("google"),
    FACEBOOK("facebook"),
    MICROSOFT("microsoft"),
    LINKEDIN("linkedin"),
    GITLAB("gitlab"),
    KEYCLOAK("keycloak"),
    OKTA("okta"),
    APPLE("apple");

    private final String registrationId;

    OAuthProvider(String registrationId) {
        this.registrationId = registrationId;
    }

    public String getRegistrationId() {
        return registrationId;
    }

    public static OAuthProvider fromRegistrationId(String registrationId) {
        for (OAuthProvider p : values()) {
            if (p.registrationId.equalsIgnoreCase(registrationId)) {
                return p;
            }
        }
        throw new IllegalArgumentException("Unsupported OAuth provider: " + registrationId);
    }
}
