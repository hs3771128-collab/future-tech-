package com.futuretech.auth.infrastructure.persistence;

import com.futuretech.shared.domain.passwordreset.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, UUID> {
    Optional<PasswordResetToken> findByTokenHash(String tokenHash);
    long countByUserIdAndCreatedAtAfter(String userId, LocalDateTime after);
    void deleteByUserId(String userId);
}
