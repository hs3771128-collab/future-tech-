package com.futuretech.auth.application;

import com.futuretech.auth.api.dto.ForgotPasswordResponse;
import com.futuretech.auth.api.dto.LockoutStatusResponse;
import com.futuretech.auth.domain.User;
import com.futuretech.auth.domain.exception.*;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.shared.domain.audit.AuditEvent;
import com.futuretech.shared.infrastructure.event.AuditEventPublisher;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ForgotPasswordService {

    private static final Logger log = LoggerFactory.getLogger(ForgotPasswordService.class);

    private final UserRepository userRepository;
    private final PasswordResetService passwordResetService;
    private final PasswordResetEmailService passwordResetEmailService;
    private final EmailVerificationService emailVerificationService;
    private final AccountLockoutService accountLockoutService;
    private final AuditEventPublisher auditEventPublisher;

    public LockoutStatusResponse getLockoutStatus(String email) {
        return accountLockoutService.getLockoutStatus(email);
    }

    public ForgotPasswordResponse requestPasswordReset(String email, String remoteAddr, String userAgent) {
        User user = userRepository.findByEmailIgnoreCase(email)
            .orElse(null);

        if (user == null) {
            log.info("[AUTH] Forgot password request for non-existent email");
            return new ForgotPasswordResponse("0000");
        }

        if (!passwordResetService.canRequestReset(user.getId().toString())) {
            throw RateLimitExceededException.passwordReset();
        }

        var generated = passwordResetService.generateToken(user.getId().toString());
        passwordResetEmailService.sendPasswordResetEmail(user.getEmail(), generated.rawToken());

        auditEventPublisher.publish(
            AuditEvent.PASSWORD_RESET_REQUEST,
            user.getId().toString(), user.getUsername(),
            remoteAddr, userAgent,
            "/api/auth/forgot-password", "POST", true, null
        );

        log.info("[AUTH] Forgot password request processed for userId={}", user.getId());
        return new ForgotPasswordResponse(generated.rawToken());
    }

    public String verifyPin(String pinCode) {
        String tokenHash = passwordResetService.verifyPinAndgetToken(pinCode);
        if (tokenHash == null) {
            throw InvalidTokenException.pinCode();
        }
        return tokenHash;
    }

    public void resetPassword(String token, String newPassword) {
        boolean success = passwordResetService.resetPassword(token, newPassword);
        if (!success) {
            throw InvalidTokenException.passwordReset();
        }
    }

    public void verifyEmail(String token) {
        boolean success = emailVerificationService.verifyEmail(token);
        if (!success) {
            throw InvalidTokenException.emailVerification();
        }
    }

    public void resendVerification(String email, String remoteAddr, String userAgent) {
        User user = userRepository.findByEmailIgnoreCase(email).orElse(null);

        if (user == null || user.isEmailVerified()) {
            return;
        }

        if (!emailVerificationService.canResend(user.getId().toString())) {
            throw RateLimitExceededException.emailVerification();
        }

        var generated = emailVerificationService.generateToken(user.getId().toString(), user.getEmail());
        passwordResetEmailService.sendVerificationEmail(user.getEmail(), generated.rawToken());

        auditEventPublisher.publish(
            AuditEvent.EMAIL_VERIFICATION_SENT,
            user.getId().toString(), user.getUsername(),
            remoteAddr, userAgent,
            "/api/auth/resend-verification", "POST", true, null
        );
    }
}
