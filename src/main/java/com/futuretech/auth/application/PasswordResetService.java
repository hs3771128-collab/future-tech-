package com.futuretech.auth.application;

import com.futuretech.auth.infrastructure.persistence.PasswordResetTokenRepository;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.shared.domain.passwordreset.PasswordResetToken;
import com.futuretech.shared.infrastructure.event.AuditEventPublisher;
import com.futuretech.shared.utils.TokenHashUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PasswordResetService {

    private final PasswordResetTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditEventPublisher auditEventPublisher;

    @Value("${auth.password-reset.token-expiry-minutes:30}")
    private int tokenExpiryMinutes;

    @Value("${auth.password-reset.max-requests-per-hour:3}")
    private int maxRequestsPerHour;

    public record GeneratedToken(String rawToken, PasswordResetToken entity) {}

    public GeneratedToken generateToken(String userId) {
        String rawToken = TokenHashUtil.generateRawToken();
        String tokenHash = TokenHashUtil.hashToken(rawToken);

        PasswordResetToken entity = PasswordResetToken.builder()
            .userId(userId)
            .tokenHash(tokenHash)
            .expiresAt(LocalDateTime.now().plusMinutes(tokenExpiryMinutes))
            .used(false)
            .build();

        PasswordResetToken saved = tokenRepository.save(entity);
        return new GeneratedToken(rawToken, saved);
    }

    public boolean canRequestReset(String userId) {
        long count = tokenRepository.countByUserIdAndCreatedAtAfter(
            userId, LocalDateTime.now().minusHours(1));
        return count < maxRequestsPerHour;
    }

    @Transactional
    public boolean resetPassword(String rawToken, String newPassword) {
        String tokenHash = TokenHashUtil.hashToken(rawToken);
        return tokenRepository.findByTokenHash(tokenHash)
            .filter(token -> !token.isUsed())
            .filter(token -> !token.isExpired())
            .map(token -> {
                token.setUsed(true);
                tokenRepository.save(token);
                userRepository.findById(UUID.fromString(token.getUserId())).ifPresent(user -> {
                    user.setPassword(passwordEncoder.encode(newPassword));
                    userRepository.save(user);
                });
                auditEventPublisher.publish(
                    com.futuretech.shared.domain.audit.AuditEvent.PASSWORD_RESET_COMPLETE,
                    token.getUserId(), null, null, null, null, null, true, null
                );
                return true;
            })
            .orElse(false);
    }

    @Transactional
    public void invalidateAllTokens(String userId) {
        tokenRepository.deleteByUserId(userId);
    }

    @Transactional
    public String verifyPinAndgetToken(String rawToken) {
        String tokenHash = TokenHashUtil.hashToken(rawToken);
        return tokenRepository.findByTokenHash(tokenHash)
            .filter(token -> !token.isUsed())
            .filter(token -> !token.isExpired())
            .map(token -> {
                return token.getTokenHash();
            })
            .orElse(null);
    }
}
