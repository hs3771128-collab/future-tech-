package com.futuretech.auth.application;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class OAuth2FailureHandler implements AuthenticationFailureHandler {

    private static final Logger log = LoggerFactory.getLogger(OAuth2FailureHandler.class);

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException exception) throws IOException {
        String errorCode = "unknown";
        String errorDescription = "OAuth2 login failed. Please try again.";

        if (exception instanceof OAuth2AuthenticationException oAuth2Ex) {
            OAuth2Error oauth2Error = oAuth2Ex.getError();
            errorCode = oauth2Error.getErrorCode();

            switch (errorCode) {
                case OAuth2ErrorCodes.ACCESS_DENIED -> {
                    errorDescription = "Access was denied. Please grant the required permissions and try again.";
                    log.warn("OAuth2 access denied from {}: {}", request.getRemoteAddr(), oauth2Error.getDescription());
                }
                case OAuth2ErrorCodes.INVALID_CLIENT -> {
                    errorDescription = "OAuth2 provider is not configured correctly. Please contact support.";
                    log.error("OAuth2 invalid client configuration: {}", oauth2Error.getDescription());
                }
                case OAuth2ErrorCodes.INVALID_GRANT -> {
                    errorDescription = "The authorization has expired. Please try again.";
                    log.warn("OAuth2 invalid grant from {}: {}", request.getRemoteAddr(), oauth2Error.getDescription());
                }
                case "invalid_token" -> {
                    errorDescription = "The OAuth2 token is invalid or has expired. Please try again.";
                    log.warn("OAuth2 invalid token from {}: {}", request.getRemoteAddr(), oauth2Error.getDescription());
                }
                default -> {
                    if (exception.getMessage() != null && exception.getMessage().contains("account is disabled")) {
                        errorDescription = "Your account has been disabled. Please contact support.";
                    } else if (exception.getMessage() != null && exception.getMessage().contains("already linked to another user")) {
                        errorDescription = "This provider account is already linked to another user.";
                    } else {
                        errorDescription = "OAuth2 login failed: " + oauth2Error.getDescription();
                    }
                    log.error("OAuth2 error [{}] from {}: {}", errorCode, request.getRemoteAddr(), oauth2Error.getDescription());
                }
            }
        } else {
            log.error("OAuth2 login failure from {}: {}", request.getRemoteAddr(), exception.getMessage());
            if (exception.getMessage() != null) {
                if (exception.getMessage().contains("account is disabled")) {
                    errorDescription = "Your account has been disabled. Please contact support.";
                } else if (exception.getMessage().contains("account is locked")) {
                    errorDescription = "Your account is temporarily locked. Please try again later.";
                }
            }
        }

        String encodedDescription = java.net.URLEncoder.encode(errorDescription, java.nio.charset.StandardCharsets.UTF_8);
        response.sendRedirect(request.getContextPath() + "/login?error=true&oauth_error=" + encodedDescription);
    }
}
