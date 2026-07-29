package com.futuretech.shared.infrastructure.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;

import java.util.*;

@Component
public class CookieOAuth2AuthorizationRequestRepository implements AuthorizationRequestRepository<OAuth2AuthorizationRequest> {

    private static final Logger log = LoggerFactory.getLogger(CookieOAuth2AuthorizationRequestRepository.class);

    private static final String AUTH_REQUEST_COOKIE = "oauth2_auth_request";
    private static final String REDIRECT_URI_COOKIE = "oauth2_redirect_uri";
    private static final int COOKIE_EXPIRE_SECONDS = 300;
    private static final String COOKIE_PATH = "/";

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public OAuth2AuthorizationRequest loadAuthorizationRequest(HttpServletRequest request) {
        Cookie cookie = findCookie(request, AUTH_REQUEST_COOKIE);
        if (cookie == null) {
            return null;
        }
        try {
            Map<String, Object> data = objectMapper.readValue(
                    Base64.getUrlDecoder().decode(cookie.getValue()),
                    new TypeReference<>() {});
            return buildAuthorizationRequest(data);
        } catch (Exception e) {
            log.warn("Failed to deserialize OAuth2 authorization request: {}", e.getMessage());
            return null;
        }
    }

    @Override
    public void saveAuthorizationRequest(OAuth2AuthorizationRequest authorizationRequest,
                                         HttpServletRequest request,
                                         HttpServletResponse response) {
        Assert.notNull(authorizationRequest, "authorizationRequest cannot be null");
        Assert.notNull(response, "response cannot be null");

        try {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("authorizationUri", authorizationRequest.getAuthorizationUri());
            data.put("clientId", authorizationRequest.getClientId());
            data.put("redirectUri", authorizationRequest.getRedirectUri());
            data.put("scopes", authorizationRequest.getScopes());
            data.put("state", authorizationRequest.getState());
            data.put("additionalParameters", authorizationRequest.getAdditionalParameters());

            Map<String, Object> attributes = new LinkedHashMap<>(authorizationRequest.getAttributes());
            data.put("attributes", attributes);

            String encoded = Base64.getUrlEncoder().withoutPadding().encodeToString(
                    objectMapper.writeValueAsBytes(data));
            addCookie(response, AUTH_REQUEST_COOKIE, encoded);

            String redirectUri = request.getParameter("redirect_uri");
            if (StringUtils.hasText(redirectUri)) {
                addCookie(response, REDIRECT_URI_COOKIE, redirectUri);
            }
        } catch (JsonProcessingException e) {
            log.error("Failed to save OAuth2 authorization request: {}", e.getMessage(), e);
        }
    }

    @Override
    public OAuth2AuthorizationRequest removeAuthorizationRequest(HttpServletRequest request,
                                                                 HttpServletResponse response) {
        OAuth2AuthorizationRequest authRequest = loadAuthorizationRequest(request);
        deleteCookie(request, response, AUTH_REQUEST_COOKIE);
        deleteCookie(request, response, REDIRECT_URI_COOKIE);
        return authRequest;
    }

    private OAuth2AuthorizationRequest buildAuthorizationRequest(Map<String, Object> data) {
        OAuth2AuthorizationRequest.Builder builder = OAuth2AuthorizationRequest
                .authorizationCode()
                .authorizationUri((String) data.get("authorizationUri"))
                .clientId((String) data.get("clientId"));

        if (data.containsKey("redirectUri")) {
            builder.redirectUri((String) data.get("redirectUri"));
        }
        if (data.containsKey("scopes")) {
            builder.scopes(new LinkedHashSet<>((Collection<String>) data.get("scopes")));
        }
        if (data.containsKey("state")) {
            builder.state((String) data.get("state"));
        }
        if (data.containsKey("additionalParameters")) {
            builder.additionalParameters(new LinkedHashMap<>((Map<String, Object>) data.get("additionalParameters")));
        }
        if (data.containsKey("attributes")) {
            builder.attributes(attrs -> attrs.putAll((Map<String, Object>) data.get("attributes")));
        }

        return builder.build();
    }

    private void addCookie(HttpServletResponse response, String name, String value) {
        Cookie cookie = new Cookie(name, value);
        cookie.setPath(COOKIE_PATH);
        cookie.setHttpOnly(true);
        cookie.setSecure(true);
        cookie.setMaxAge(COOKIE_EXPIRE_SECONDS);
        cookie.setAttribute("SameSite", "Lax");
        response.addCookie(cookie);
    }

    private void deleteCookie(HttpServletRequest request, HttpServletResponse response, String name) {
        Cookie cookie = new Cookie(name, "");
        cookie.setPath(COOKIE_PATH);
        cookie.setHttpOnly(true);
        cookie.setSecure(true);
        cookie.setMaxAge(0);
        cookie.setAttribute("SameSite", "Lax");
        response.addCookie(cookie);
    }

    private Cookie findCookie(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        for (Cookie cookie : cookies) {
            if (name.equals(cookie.getName())) {
                return cookie;
            }
        }
        return null;
    }
}
