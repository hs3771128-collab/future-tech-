package com.futuretech.auth.application;

import com.futuretech.auth.infrastructure.persistence.EmailVerificationTokenRepository;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.shared.domain.verification.EmailVerificationToken;
import com.futuretech.shared.infrastructure.event.AuditEventPublisher;
import com.futuretech.shared.utils.TokenHashUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EmailVerificationService {

    private final EmailVerificationTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final AuditEventPublisher auditEventPublisher;

    @Value("${auth.verification.token-expiry-hours:24}")
    private int tokenExpiryHours;

    @Value("${auth.verification.max-resends-per-hour:3}")
    private int maxResendsPerHour;

    @Value("${auth.verification.max-resend-count:5}")
    private int maxResendCount;

    public record GeneratedToken(String rawToken, EmailVerificationToken entity) {}

    public GeneratedToken generateToken(String userId, String email) {
        String rawToken = TokenHashUtil.generateRawToken();
        String tokenHash = TokenHashUtil.hashToken(rawToken);

        EmailVerificationToken entity = EmailVerificationToken.builder()
            .userId(userId)
            .email(email)
            .tokenHash(tokenHash)
            .expiresAt(LocalDateTime.now().plusHours(tokenExpiryHours))
            .verified(false)
            .resendCount(0)
            .build();

        EmailVerificationToken saved = tokenRepository.save(entity);
        return new GeneratedToken(rawToken, saved);
    }

    @Transactional
    public boolean verifyEmail(String rawToken) {
        String tokenHash = TokenHashUtil.hashToken(rawToken);
        return tokenRepository.findByTokenHash(tokenHash)
            .filter(token -> !token.isVerified())
            .filter(token -> !token.isExpired())
            .map(token -> {
                token.setVerified(true);
                tokenRepository.save(token);
                userRepository.findById(UUID.fromString(token.getUserId())).ifPresent(user -> {
                    user.setEmailVerified(true);
                    userRepository.save(user);
                });
                auditEventPublisher.publish(
                    com.futuretech.shared.domain.audit.AuditEvent.EMAIL_VERIFIED,
                    token.getUserId(), null, null, null, null, null, true, null
                );
                return true;
            })
            .orElse(false);
    }

    public boolean canResend(String userId) {
        return tokenRepository.findTopByUserIdAndEmailOrderByCreatedAtDesc(userId, null)
            .map(token -> {
                long recentCount = tokenRepository.countByUserIdAndCreatedAtAfter(
                    userId, LocalDateTime.now().minusHours(1));
                return recentCount < maxResendsPerHour && token.getResendCount() < maxResendCount;
            })
            .orElse(true);
    }
}
