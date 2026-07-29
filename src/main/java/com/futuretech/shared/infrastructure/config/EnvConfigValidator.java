package com.futuretech.shared.infrastructure.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class EnvConfigValidator {

    private static final Logger log = LoggerFactory.getLogger(EnvConfigValidator.class);

    @Value("${DB_PASSWORD:#{null}}")
    private String dbPassword;

    @Value("${JWT_SECRET:${jwt.secret:#{null}}}")
    private String jwtSecret;

    @Value("${SMTP_USERNAME:#{null}}")
    private String smtpUsername;

    @Value("${SMTP_PASSWORD:#{null}}")
    private String smtpPassword;

    @PostConstruct
    public void validateSecrets() {
        if (dbPassword == null || dbPassword.isEmpty()) {
            log.warn("DB_PASSWORD environment variable not set — using default fallback");
        }
        if (jwtSecret == null || jwtSecret.isEmpty()) {
            log.error("JWT_SECRET environment variable not set. Authentication will fail.");
            throw new IllegalStateException("JWT_SECRET environment variable is required");
        }
        if (jwtSecret != null && jwtSecret.length() < 32) {
            log.error("JWT_SECRET must be at least 32 characters for HMAC-SHA security");
            throw new IllegalStateException("JWT_SECRET must be at least 32 characters");
        }
        if (smtpUsername == null || smtpUsername.isEmpty()) {
            log.warn("SMTP_USERNAME not set — email sending will fail");
        }
        if (smtpPassword == null || smtpPassword.isEmpty()) {
            log.warn("SMTP_PASSWORD not set — email sending will fail");
        }
        if (dbPassword == null && jwtSecret == null && smtpUsername == null && smtpPassword == null) {
            log.info("All secrets loaded from environment variables");
        }
    }
}
