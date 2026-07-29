package com.futuretech.auth.infrastructure.email;

import com.futuretech.auth.application.PasswordResetEmailService;
import com.futuretech.notification.application.EmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DefaultPasswordResetEmailService implements PasswordResetEmailService {

    private final EmailService emailService;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    @Override
    public void sendPasswordResetEmail(String to, String rawToken) {
        String resetUrl = baseUrl + "/auth/reset-password?token=" + rawToken;
        String subject = "Password Reset Request";
        String body = String.format("""
            You have requested a password reset.
            
            Click the link below to reset your password:
            %s
            
            This link will expire in 30 minutes.
            
            If you did not request this, please ignore this email.
            """, resetUrl);
        emailService.sendTransactionalEmail(to, subject, body);
    }

    @Override
    public void sendVerificationEmail(String to, String rawToken) {
        String verifyUrl = baseUrl + "/auth/verify-email?token=" + rawToken;
        String subject = "Verify Your Email Address";
        String body = String.format("""
            Welcome! Please verify your email address.
            
            Click the link below to verify your email:
            %s
            
            This link will expire in 24 hours.
            """, verifyUrl);
        emailService.sendTransactionalEmail(to, subject, body);
    }
}
