package com.futuretech.auth.application;

import com.futuretech.auth.api.dto.LockoutActionResponse;
import com.futuretech.auth.api.dto.LockoutListItemDTO;
import com.futuretech.auth.domain.User;
import com.futuretech.auth.domain.exception.UserNotFoundException;
import com.futuretech.auth.infrastructure.persistence.AccountLockoutRepository;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.shared.domain.lockout.AccountLockout;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class AdminLockoutManagementService {

    private static final Logger log = LoggerFactory.getLogger(AdminLockoutManagementService.class);

    private final AccountLockoutRepository accountLockoutRepository;
    private final UserRepository userRepository;
    private final AccountLockoutService accountLockoutService;

    @Transactional(readOnly = true)
    public List<LockoutListItemDTO> getAllLockouts() {
        List<AccountLockout> lockouts = accountLockoutRepository.findAll();

        return lockouts.stream().map(lockout -> {
            var userOpt = userRepository.findById(UUID.fromString(lockout.getUserId()));
            String email = userOpt.map(User::getEmail).orElse("unknown");
            String username = userOpt.map(User::getUsername).orElse("unknown");

            long minutesRemaining = 0;
            if (lockout.getLockedUntil() != null) {
                minutesRemaining = Duration.between(LocalDateTime.now(), lockout.getLockedUntil()).toMinutes();
                if (minutesRemaining < 0) minutesRemaining = 0;
            }

            return new LockoutListItemDTO(
                lockout.getId().toString(),
                lockout.getUserId(),
                email,
                username,
                lockout.getFailedAttempts(),
                lockout.getLockedUntil() != null ? lockout.getLockedUntil().toString() : null,
                minutesRemaining,
                lockout.isLocked(),
                lockout.isPermanentlyLocked(),
                lockout.getLockReason() != null ? lockout.getLockReason().name() : null
            );
        }).toList();
    }

    public LockoutActionResponse unlockUser(String userId, String adminUserId) {
        User user = userRepository.findById(UUID.fromString(userId))
            .orElseThrow(() -> UserNotFoundException.byId(userId));

        accountLockoutService.unlockAccount(userId, adminUserId);
        log.info("[ADMIN-LOCKOUT] User {} ({}) unlocked successfully", user.getUsername(), user.getEmail());

        return new LockoutActionResponse(userId, user.getEmail(), user.getUsername());
    }

    public LockoutActionResponse lockUser(String userId) {
        User user = userRepository.findById(UUID.fromString(userId))
            .orElseThrow(() -> UserNotFoundException.byId(userId));

        accountLockoutService.recordFailedLogin(userId, user.getUsername());
        accountLockoutService.recordFailedLogin(userId, user.getUsername());
        accountLockoutService.recordFailedLogin(userId, user.getUsername());

        log.info("[ADMIN-LOCKOUT] User {} ({}) locked manually", user.getUsername(), user.getEmail());

        return new LockoutActionResponse(userId, user.getEmail(), user.getUsername());
    }
}
