package com.futuretech.shared.infrastructure.config;

import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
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

public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtTokenProvider jwtTokenProvider;
    private final UserRepository userRepository;
    private final AuthorityMapper authorityMapper;
    private final ObjectMapper objectMapper;

    public JwtAuthFilter(JwtTokenProvider jwtTokenProvider, UserRepository userRepository, AuthorityMapper authorityMapper, ObjectMapper objectMapper) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.userRepository = userRepository;
        this.authorityMapper = authorityMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        if (SecurityContextHolder.getContext().getAuthentication() != null) {
            chain.doFilter(request, response);
            return;
        }

        String token = extractTokenFromHeader(request);
        if (token == null || !jwtTokenProvider.validateToken(token)) {
            chain.doFilter(request, response);
            return;
        }

        try {
            String email = jwtTokenProvider.getEmailFromToken(token);
            Optional<User> userOpt = userRepository.findByEmailIgnoreCase(email);
            if (userOpt.isEmpty() || !userOpt.get().isEnabled()) {
                chain.doFilter(request, response);
                return;
            }

            User user = userOpt.get();
            Collection<? extends GrantedAuthority> authorities = getAuthorities(user);
            UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(user.getEmail(), null, authorities);
            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(auth);
        } catch (Exception ignored) {}

        chain.doFilter(request, response);
    }

    private String extractTokenFromHeader(HttpServletRequest request) {
        String header = request.getHeader(AUTHORIZATION_HEADER);
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            return null;
        }
        return header.substring(BEARER_PREFIX.length());
    }

    private Collection<? extends GrantedAuthority> getAuthorities(User user) {
        java.util.Set<GrantedAuthority> authorities = new java.util.HashSet<>();
        for (com.futuretech.auth.domain.Role role : user.getRoles()) {
            String roleName = role.getName().toUpperCase();
            authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_" + roleName));
            switch (roleName) {
                case "ADMIN" -> addAdminAuthorities(authorities);
                case "STUDENT" -> addStudentAuthorities(authorities);
                case "FINANCE" -> addFinanceAuthorities(authorities);
                case "CANTEEN_STAFF" -> addCanteenAuthorities(authorities);
                case "LECTURER" -> addLecturerAuthorities(authorities);
                case "STAFF" -> addStaffAuthorities(authorities);
            }
        }
        return authorities;
    }

    private void addAll(java.util.Set<GrantedAuthority> set, String... auths) {
        for (String a : auths) {
            set.add(new org.springframework.security.core.authority.SimpleGrantedAuthority(a));
        }
    }

    private void addAdminAuthorities(java.util.Set<GrantedAuthority> a) {
        addAll(a, "enrollment:read","enrollment:write","enrollment:approve","finance:read","finance:write","finance:manage","canteen:read","canteen:write","canteen:manage","academics:read","academics:write","student:read","student:write","reports:read","profile:read","profile:write","user:read","user:write","notification:read","notification:write");
    }

    private void addStudentAuthorities(java.util.Set<GrantedAuthority> a) {
        addAll(a, "enrollment:read","enrollment:write","finance:read","finance:write","canteen:read","canteen:write","academics:read","student:read","profile:read","profile:write","notification:read","notification:write");
    }

    private void addFinanceAuthorities(java.util.Set<GrantedAuthority> a) {
        addAll(a, "finance:read","finance:write","finance:manage","profile:read","profile:write");
    }

    private void addCanteenAuthorities(java.util.Set<GrantedAuthority> a) {
        addAll(a, "canteen:read","canteen:write","canteen:manage","profile:read","profile:write");
    }

    private void addLecturerAuthorities(java.util.Set<GrantedAuthority> a) {
        addAll(a, "lecturer:read","lecturer:write","profile:read","notification:read","notification:write");
    }

    private void addStaffAuthorities(java.util.Set<GrantedAuthority> a) {
        addAll(a, "enrollment:read","finance:read","canteen:read","academics:read","student:read","student:write","profile:read","profile:write","user:read");
    }
}
