package com.futuretech.shared.infrastructure.config;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenProviderTest {

    private static final String SECRET = "ThisIsASecretKeyForTestingPurposesOnly12345678";
    private static final long EXPIRATION = 3600000;
    private JwtTokenProvider jwtTokenProvider;

    @BeforeEach
    void setUp() {
        jwtTokenProvider = new JwtTokenProvider(SECRET, EXPIRATION);
    }

    @Test
    @DisplayName("Should generate and validate a token successfully")
    void generateAndValidateToken() {
        UUID userId = UUID.randomUUID();
        String email = "test@futuretech.edu";
        List<String> roles = List.of("STUDENT");

        String token = jwtTokenProvider.generateToken(userId, email, roles);
        assertNotNull(token);
        assertTrue(jwtTokenProvider.validateToken(token));
    }

    @Test
    @DisplayName("Should extract userId from token")
    void extractUserId() {
        UUID userId = UUID.randomUUID();
        String token = jwtTokenProvider.generateToken(userId, "test@futuretech.edu", List.of("ADMIN"));
        assertEquals(userId, jwtTokenProvider.getUserIdFromToken(token));
    }

    @Test
    @DisplayName("Should extract email from token")
    void extractEmail() {
        String email = "admin@futuretech.edu";
        String token = jwtTokenProvider.generateToken(UUID.randomUUID(), email, List.of("ADMIN"));
        assertEquals(email, jwtTokenProvider.getEmailFromToken(token));
    }

    @Test
    @DisplayName("Should extract roles from token")
    void extractRoles() {
        List<String> roles = List.of("ADMIN", "FINANCE");
        String token = jwtTokenProvider.generateToken(UUID.randomUUID(), "admin@futuretech.edu", roles);
        assertTrue(jwtTokenProvider.getRolesFromToken(token).containsAll(roles));
    }

    @Test
    @DisplayName("Should reject invalid token")
    void rejectInvalidToken() {
        assertFalse(jwtTokenProvider.validateToken("invalid-token"));
    }

    @Test
    @DisplayName("Should reject tampered token")
    void rejectTamperedToken() {
        String token = jwtTokenProvider.generateToken(UUID.randomUUID(), "test@futuretech.edu", List.of("STUDENT"));
        String tampered = token.substring(0, token.length() - 5) + "XXXXX";
        assertFalse(jwtTokenProvider.validateToken(tampered));
    }
}