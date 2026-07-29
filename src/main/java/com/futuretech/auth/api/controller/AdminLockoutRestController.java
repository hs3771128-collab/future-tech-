package com.futuretech.auth.api.controller;

import com.futuretech.auth.application.AccountLockoutService;
import com.futuretech.auth.infrastructure.persistence.AccountLockoutRepository;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.shared.api.ApiResponse;
import com.futuretech.shared.domain.lockout.AccountLockout;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/lockout")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('admin:write')")
public class AdminLockoutRestController {

    private static final Logger log = LoggerFactory.getLogger(AdminLockoutRestController.class);

    private final AccountLockoutService accountLockoutService;
    private final AccountLockoutRepository accountLockoutRepository;
    private final UserRepository userRepository;

    @GetMapping("/list")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>>
 listLockouts() {
        log.info("[ADMIN-LOCKOUT] List all lockouts");
        List<AccountLockout> lockouts = accountLockoutRepository.findAll();

        List<Map<String, Object>> data = lockouts.stream().map(lockout -> {
            String email = userRepository.findById(UUID.fromString(lockout.getUserId()))
                .map(user -> user.getEmail()).orElse("unknown");
            String username = userRepository.findById(UUID.fromString(lockout.getUserId()))
                .map(user -> user.getUsername()).orElse("unknown");

            long minutesRemaining = 0;
            if (lockout.getLockedUntil() != null) {
                minutesRemaining = java.time.Duration.between(LocalDateTime.now(), lockout.getLockedUntil()).toMinutes();
                if (minutesRemaining <= 0) minutesRemaining = 0;
            }

            return Map.<String, Object>of(
                "id", lockout.getId().toString(),
                "userId", lockout.getUserId(),
                "email", email,
                "username", username,
                "failedAttempts", lockout.getFailedAttempts(),
                "lockedUntil", lockout.getLockedUntil() != null ? lockout.getLockedUntil().toString() : null,
                "minutesRemaining", minutesRemaining,
                "locked", lockout.isLocked(),
                "permanentlyLocked", lockout.isPermanentlyLocked(),
                "lockReason", lockout.getLockReason() != null ? lockout.getLockReason().name() : null
            );
        }).toList();

        return ResponseEntity.ok(ApiResponse.success("Lockouts retrieved", data));
    }

    @PostMapping("/unlock/{userId}")
    public ResponseEntity<ApiResponse<Map<String, String>>> unlockUser(
            @PathVariable String userId,
            HttpServletRequest httpRequest) {
        log.info("[ADMIN-LOCKOUT] Unlock userId={} by admin", userId);
        return userRepository.findById(UUID.fromString(userId))
            .map(user -> {
                String adminUserId = (String) httpRequest.getAttribute("jwtUserId");
                accountLockoutService.unlockAccount(userId, adminUserId);
                log.info("[ADMIN-LOCKOUT] User {} ({}) unlocked successfully", user.getUsername(), user.getEmail());
                return ResponseEntity.ok(ApiResponse.success("Account unlocked successfully", Map.of(
                    "userId", userId,
                    "email", user.getEmail(),
                    "username", user.getUsername()
                )));
            })
            .orElse(new ResponseEntity<>(ApiResponse.error("User not found"), HttpStatus.NOT_FOUND));
    }

    @PostMapping("/lock/{userId}")
    public ResponseEntity<ApiResponse<Map<String, String>>> lockUser(@PathVariable String userId) {
        log.info("[ADMIN-LOCKOUT] Manual lock userId={}", userId);
        return userRepository.findById(UUID.fromString(userId))
            .map(user -> {
                accountLockoutService.recordFailedLogin(userId, user.getUsername());
                accountLockoutService.recordFailedLogin(userId, user.getUsername());
                accountLockoutService.recordFailedLogin(userId, user.getUsername());
                log.info("[ADMIN-LOCKOUT] User {} ({}) locked manually", user.getUsername(), user.getEmail());
                return ResponseEntity.ok(ApiResponse.success("Account locked successfully", Map.of(
                    "userId", userId,
                    "email", user.getEmail(),
                    "username", user.getUsername()
                )));
            })
            .orElse(new ResponseEntity<>(ApiResponse.error("User not found"), HttpStatus.NOT_FOUND));
    }
}
