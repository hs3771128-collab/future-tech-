package com.futuretech.auth.application;

import com.futuretech.auth.domain.Role;
import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.shared.infrastructure.config.JwtTokenProvider;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class OAuth2LoginSuccessHandler implements AuthenticationSuccessHandler {

    private static final Logger log = LoggerFactory.getLogger(OAuth2LoginSuccessHandler.class);

    private final UserRepository userRepository;
    private final JwtTokenProvider jwtTokenProvider;

    public OAuth2LoginSuccessHandler(UserRepository userRepository, JwtTokenProvider jwtTokenProvider) {
        this.userRepository = userRepository;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();
        String email = (String) oAuth2User.getAttributes().get("email");

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new RuntimeException("User not found after OAuth2 login: " + email));

        Set<String> roleNames = user.getRoles().stream().map(Role::getName).collect(Collectors.toSet());
        String token = jwtTokenProvider.generateToken(
                user.getId(), user.getEmail(), roleNames.stream().toList());

        Cookie jwtCookie = new Cookie("jwt_token", token);
        jwtCookie.setPath("/");
        jwtCookie.setHttpOnly(true);
        jwtCookie.setMaxAge((int) (86400000 / 1000));
        response.addCookie(jwtCookie);

        log.info("OAuth2 login successful for user: {}", email);

        String redirectUrl = resolveRedirectUrl(authentication);
        response.sendRedirect(request.getContextPath() + redirectUrl);
    }

    private String resolveRedirectUrl(Authentication authentication) {
        for (var authority : authentication.getAuthorities()) {
            String role = authority.getAuthority();
            if ("ROLE_ADMIN".equals(role)) return "/admin/dashboard";
            if ("ROLE_STUDENT".equals(role)) return "/student/dashboard";
            if ("ROLE_LECTURER".equals(role)) return "/lecturer/dashboard";
            if ("ROLE_FINANCE".equals(role)) return "/finance/dashboard";
            if ("ROLE_CANTEEN_STAFF".equals(role)) return "/canteen/dashboard";
            if ("ROLE_LEAD_GENERATOR".equals(role)) return "/generator/dashboard";
            if ("ROLE_ADMISSION_COUNSELOR".equals(role)) return "/counselor/dashboard";
        }
        return "/";
    }
}
