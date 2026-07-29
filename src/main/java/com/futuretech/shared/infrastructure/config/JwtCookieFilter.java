package com.futuretech.shared.infrastructure.config;

import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.shared.infrastructure.config.AuthorityMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collection;
import java.util.Optional;

public class JwtCookieFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;
    private final UserRepository userRepository;
    private final AuthorityMapper authorityMapper;

    public JwtCookieFilter(JwtTokenProvider jwtTokenProvider, UserRepository userRepository, AuthorityMapper authorityMapper) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.userRepository = userRepository;
        this.authorityMapper = authorityMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        if (SecurityContextHolder.getContext().getAuthentication() != null) {
            chain.doFilter(request, response);
            return;
        }

        String token = extractTokenFromCookie(request);
        if (token == null || !jwtTokenProvider.validateToken(token)) {
            chain.doFilter(request, response);
            return;
        }

        try {
            String email = jwtTokenProvider.getEmailFromToken(token);
            Optional<User> userOpt = userRepository.findByEmailIgnoreCase(email);
            if (userOpt.isEmpty()) {
                clearJwtCookie(response);
                chain.doFilter(request, response);
                return;
            }

            User user = userOpt.get();
            if (!user.isEnabled()) {
                clearJwtCookie(response);
                chain.doFilter(request, response);
                return;
            }

            Collection<? extends GrantedAuthority> authorities = getAuthorities(user);
            UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(user.getEmail(), null, authorities);
            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(auth);
        } catch (Exception e) {
            clearJwtCookie(response);
        }

        chain.doFilter(request, response);
    }

    private String extractTokenFromCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        for (Cookie cookie : cookies) {
            if ("jwt_token".equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private void clearJwtCookie(HttpServletResponse response) {
        Cookie cookie = new Cookie("jwt_token", null);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(0);
        response.addCookie(cookie);
    }

    private Collection<? extends GrantedAuthority> getAuthorities(User user) {
        java.util.Set<GrantedAuthority> authorities = new java.util.HashSet<>();
        for (com.futuretech.auth.domain.Role role : user.getRoles()) {
            String roleName = role.getName().toUpperCase();
            authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_" + roleName));
            switch (roleName) {
                case "ADMIN" -> {
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("enrollment:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("enrollment:write"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("enrollment:approve"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("finance:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("finance:write"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("finance:manage"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("canteen:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("canteen:write"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("canteen:manage"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("academics:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("academics:write"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("student:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("student:write"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("reports:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("profile:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("profile:write"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("user:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("user:write"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("notification:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("notification:write"));
                }
                case "STUDENT" -> {
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("enrollment:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("enrollment:write"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("finance:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("finance:write"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("canteen:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("canteen:write"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("academics:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("student:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("profile:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("profile:write"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("notification:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("notification:write"));
                }
                case "FINANCE" -> {
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("finance:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("finance:write"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("finance:manage"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("profile:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("profile:write"));
                }
                case "CANTEEN_STAFF" -> {
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("canteen:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("canteen:write"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("canteen:manage"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("profile:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("profile:write"));
                }
                case "LECTURER" -> {
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("lecturer:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("lecturer:write"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("profile:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("notification:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("notification:write"));
                }
                case "STAFF" -> {
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("enrollment:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("finance:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("canteen:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("academics:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("student:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("student:write"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("profile:read"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("profile:write"));
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("user:read"));
                }
            }
        }
        return authorities;
    }
}
