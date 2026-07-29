package com.futuretech.auth.application.oauth;

import com.futuretech.auth.domain.OAuthProvider;

import java.util.Map;

public final class OAuthUserInfoFactory {

    private OAuthUserInfoFactory() {
    }

    public static OAuthUserInfo getOAuthUserInfo(String registrationId, Map<String, Object> attributes) {
        OAuthProvider provider = OAuthProvider.fromRegistrationId(registrationId);
        return switch (provider) {
            case GITHUB -> new GitHubOAuthUserInfo(attributes);
            case GOOGLE -> new GoogleOAuthUserInfo(attributes);
            case FACEBOOK -> new FacebookOAuthUserInfo(attributes);
            case MICROSOFT -> new MicrosoftOAuthUserInfo(attributes);
            case LINKEDIN -> new LinkedInOAuthUserInfo(attributes);
            case GITLAB -> new GitLabOAuthUserInfo(attributes);
            case KEYCLOAK -> new KeycloakOAuthUserInfo(attributes);
            case OKTA -> new OktaOAuthUserInfo(attributes);
            case APPLE -> new AppleOAuthUserInfo(attributes);
        };
    }
}
