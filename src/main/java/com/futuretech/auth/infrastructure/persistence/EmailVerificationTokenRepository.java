package com.futuretech.auth.infrastructure.persistence;

import com.futuretech.shared.domain.verification.EmailVerificationToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

public interface EmailVerificationTokenRepository extends JpaRepository<EmailVerificationToken, UUID> {
    Optional<EmailVerificationToken> findByTokenHash(String tokenHash);
    Optional<EmailVerificationToken> findTopByUserIdAndEmailOrderByCreatedAtDesc(String userId, String email);
    long countByUserIdAndCreatedAtAfter(String userId, LocalDateTime after);
    void deleteByUserId(String userId);
}
