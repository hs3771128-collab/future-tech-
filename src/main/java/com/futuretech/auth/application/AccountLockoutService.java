package com.futuretech.auth.application;

import com.futuretech.auth.api.dto.LockoutStatusResponse;
import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.AccountLockoutRepository;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.shared.domain.lockout.AccountLockout;
import com.futuretech.shared.domain.lockout.LockoutReason;
import com.futuretech.shared.infrastructure.event.AuditEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccountLockoutService {

    private final AccountLockoutRepository accountLockoutRepository;
    private final UserRepository userRepository;
    private final AuditEventPublisher auditEventPublisher;

    @Value("${auth.lockout.max-attempts:5}")
    private int maxAttempts;

    @Value("${auth.lockout.duration-minutes:15}")
    private int lockoutDurationMinutes;

    @Transactional
    public void recordFailedLogin(String userId, String username) {
        AccountLockout lockout = accountLockoutRepository.findByUserId(userId)
            .orElseGet(() -> AccountLockout.builder()
                .userId(userId)
                .failedAttempts(0)
                .permanentlyLocked(false)
                .lockReason(LockoutReason.TOO_MANY_FAILED_ATTEMPTS)
                .build());

        lockout.setFailedAttempts(lockout.getFailedAttempts() + 1);

        if (lockout.getFailedAttempts() >= maxAttempts) {
            lockout.setLockedUntil(LocalDateTime.now().plusMinutes(lockoutDurationMinutes));
            lockout.setLockReason(LockoutReason.TOO_MANY_FAILED_ATTEMPTS);
            userRepository.findById(UUID.fromString(userId)).ifPresent(user -> {
                user.setLockedUntil(lockout.getLockedUntil());
                user.setLockReason(LockoutReason.TOO_MANY_FAILED_ATTEMPTS.name());
                userRepository.save(user);
            });
            auditEventPublisher.publish(
                com.futuretech.shared.domain.audit.AuditEvent.ACCOUNT_LOCKED,
                userId, username, null, null, null, null, true, null
            );
        }

        lockout.setUpdatedAt(LocalDateTime.now());
        accountLockoutRepository.save(lockout);
    }

    @Transactional
    public void resetFailedAttempts(String userId) {
        accountLockoutRepository.findByUserId(userId).ifPresent(lockout -> {
            lockout.setFailedAttempts(0);
            lockout.setLockedUntil(null);
            lockout.setUpdatedAt(LocalDateTime.now());
            accountLockoutRepository.save(lockout);
        });
        userRepository.findById(UUID.fromString(userId)).ifPresent(user -> {
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);
            user.setLockReason(null);
            userRepository.save(user);
        });
    }

    @Transactional
    public void unlockAccount(String userId, String adminUserId) {
        accountLockoutRepository.findByUserId(userId).ifPresent(lockout -> {
            lockout.setFailedAttempts(0);
            lockout.setLockedUntil(null);
            lockout.setPermanentlyLocked(false);
            lockout.setLockedBy(adminUserId);
            lockout.setUpdatedAt(LocalDateTime.now());
            accountLockoutRepository.save(lockout);
        });
        resetFailedAttempts(userId);
    }

    public boolean isAccountLocked(String userId) {
        return accountLockoutRepository.findByUserId(userId)
            .map(AccountLockout::isLocked)
            .orElse(false);
    }

    public LockoutStatusResponse getLockoutStatus(String email) {
        Optional<User> userOpt = userRepository.findByEmailIgnoreCase(email);
        if (userOpt.isEmpty()) {
            return LockoutStatusResponse.unlocked();
        }
        String userId = userOpt.get().getId().toString();
        return accountLockoutRepository.findByUserId(userId)
            .map(lockout -> {
                long minutesRemaining = 0;
                if (lockout.getLockedUntil() != null) {
                    minutesRemaining = Duration.between(LocalDateTime.now(), lockout.getLockedUntil()).toMinutes();
                    if (minutesRemaining < 0) minutesRemaining = 0;
                }
                return new LockoutStatusResponse(
                    lockout.isLocked(),
                    lockout.getFailedAttempts(),
                    lockout.getLockedUntil() != null ? lockout.getLockedUntil().toString() : null,
                    minutesRemaining
                );
            })
            .orElse(LockoutStatusResponse.unlocked());
    }
}
